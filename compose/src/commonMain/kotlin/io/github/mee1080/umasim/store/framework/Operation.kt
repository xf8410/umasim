package io.github.mee1080.umasim.store.framework


import io.github.mee1080.umasim.store.AppContext
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlin.reflect.KClass

/**
 * Operation
 *
 * 实现针对画面上用户操作的一系列处理。
 */
sealed interface Operation<S>

typealias Reducer<S> = (S) -> S

operator fun <S> Reducer<S>.plus(other: Reducer<S>): Reducer<S> = {
    other(this(it))
}

class ActionContext<S>(appContext: AppContext, collector: ProducerScope<Reducer<S>>) : AppContext by appContext,
    ProducerScope<Reducer<S>> by collector

/**
 * 重复启动时的处理
 */
sealed interface OnRunning {

    open class Tag

    val tag: Tag?

    val cancelOnStartTags: List<Tag>

    val cancelOnStartClasses: List<KClass<*>>

    /**
     * 并行执行处理
     */
    class Parallel(
        override val cancelOnStartTags: List<Tag> = emptyList(),
        override val cancelOnStartClasses: List<KClass<out Tag>> = emptyList(),
    ) : OnRunning {
        override val tag = null
    }

    /**
     * 取消正在执行的处理，并重新执行
     */
    class CancelAndRun(
        override val tag: Tag,
        override val cancelOnStartTags: List<Tag> = emptyList(),
        override val cancelOnStartClasses: List<KClass<out Tag>> = emptyList(),
    ) : OnRunning

    /**
     * 继续正在执行的处理，不重新执行
     */
    class Ignore(
        override val tag: Tag,
        override val cancelOnStartTags: List<Tag> = emptyList(),
        override val cancelOnStartClasses: List<KClass<out Tag>> = emptyList(),
    ) : OnRunning

    companion object {
        val parallel = Parallel()
    }
}

/**
 * AsyncOperation
 *
 * Operation中进行异步处理者。
 * 通过参数接收处理开始时的State。
 * 处理结果返回一个lambda表达式，用于将该时点的State转换为新的State。
 * 通过StateHolder控制，避免并行反映处理结果。
 */
interface AsyncOperation<S> : Operation<S> {

    /**
     * 重复启动时的处理
     */
    val onRunningPolicy: OnRunning

    suspend fun execute(appContext: AppContext, state: S): Flow<Reducer<S>>
}

private class AsyncOperationImpl<S>(
    private val action: suspend ActionContext<S>.(S) -> Unit,
    override val onRunningPolicy: OnRunning,
) : AsyncOperation<S> {

    override suspend fun execute(appContext: AppContext, state: S) = channelFlow<Reducer<S>> {
        ActionContext(appContext, this).action(state)
    }
}

fun <S> AsyncOperation(
    action: suspend ActionContext<S>.(S) -> Unit,
    onRunningPolicy: OnRunning,
): AsyncOperation<S> = AsyncOperationImpl(action, onRunningPolicy)

/**
 * DirectOperation
 *
 * Operation中不需要异步处理者。
 * 以State为参数，返回新的State。
 * 为避免处理并行进行，由StateHolder控制。
 */
interface DirectOperation<S> : Operation<S> {
    fun reduce(state: S): S
}

private class DirectOperationImpl<S>(
    private val action: Reducer<S>,
) : DirectOperation<S> {
    override fun reduce(state: S) = action(state)
}

fun <S> DirectOperation(action: Reducer<S>): DirectOperation<S> = DirectOperationImpl(action)
