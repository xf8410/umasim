/*
 * Copyright 2023 mee1080
 *
 * This file is part of umasim.
 *
 * umasim is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * umasim is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with umasim.  If not, see <https://www.gnu.org/licenses/>.
 */
package io.github.mee1080.umasim.web.components.lib

import org.jetbrains.compose.web.css.*
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/**
 * CSS变量类
 *
 * 実装経緯
 * 1. Compose HTML 标准下CSS变量的设置方法
 *   1. 以字符串指定变量名，调用StyleScope.variable方法
 *   2. 生成CSSStyleVariable对象，在StyleScope内调用CSSStyleVariable.invoke方法
 *      内部使用保存在CSSStyleVariable对象中的变量名，调用1.的方法
 * 2. CSSStyleVariable对象的生成方法
 *   1. 以字符串指定变量名，调用CSSStyleVariable类的构造器
 *   2. 用顶层variable方法创建获取CSSStyleVariable对象的委托属性
 *      内部以属性名字符串为变量名，调用1.的构造函数
 * 3. StyleScope.variable方法的缺陷
 *   1. 在Element的style块内调用时，变量名开头需要"--"，没有则不会被设置
 *   2. 在StyleSheet的style块内调用时，变量名开头不需要"--"，有则不会被设置
 * 4. 使用CSSStyleVariable对象时的课题
 *   1. 由于变量名开头需要"--"，不能使用variable方法
 *   2. 由于3.的缺陷，无法让其在Element与StyleSheet两者中都工作
 *
 * Issue
 * https://github.com/JetBrains/compose-multiplatform/issues/3762
 */
open class CSSVar<T : StylePropertyValue>(
    private val name: String,
    private val fallbackValue: (() -> T)? = null,
) {

    val value get() = (fallbackValue?.let { "var($name, ${it()})" } ?: "var($name)").unsafeCast<T>()

    fun value(defaultValue: T) = ("var($name, $defaultValue)").unsafeCast<T>()

    operator fun invoke(scope: StyleScope, value: T) {
        scope.variable(variableName(scope), value)
    }

    operator fun invoke(scope: StyleScope, other: CSSVar<T>) {
        scope.variable(variableName(scope), other.value)
    }

    operator fun invoke(scope: StyleScope, other: CSSVar<T>, defaultValue: T) {
        scope.variable(variableName(scope), other.value(defaultValue))
    }

    private fun variableName(scope: StyleScope) = if (scope is CSSBuilder) name.substring(2) else name
}

val CSSVar<StylePropertyNumber>.intValue get() = value.unsafeCast<Number>().toInt()

operator fun CSSVar<StylePropertyNumber>.invoke(scope: StyleScope, value: Number) =
    invoke(scope, StylePropertyValue(value))

operator fun CSSVar<StylePropertyNumber>.invoke(
    scope: StyleScope,
    other: CSSVar<StylePropertyNumber>,
    defaultValue: Number,
) = invoke(scope, other, StylePropertyValue(defaultValue))

val CSSVar<StylePropertyString>.stringValue get() = value.unsafeCast<String>()

operator fun CSSVar<StylePropertyString>.invoke(scope: StyleScope, value: String) =
    invoke(scope, StylePropertyValue(value))

operator fun CSSVar<StylePropertyString>.invoke(
    scope: StyleScope,
    other: CSSVar<StylePropertyString>,
    defaultValue: String,
) = invoke(scope, other, StylePropertyValue(defaultValue))

fun <T : StylePropertyValue> StyleScope.setVar(cssVar: CSSVar<T>, value: T) = cssVar(this, value)
fun <T : StylePropertyValue> StyleScope.setVar(cssVar: CSSVar<T>, other: CSSVar<T>) = cssVar(this, other)
fun <T : StylePropertyValue> StyleScope.setVar(cssVar: CSSVar<T>, other: CSSVar<T>, defaultValue: T) =
    cssVar(this, other, defaultValue)

fun StyleScope.setVar(cssVar: CSSVar<StylePropertyNumber>, value: Number) = cssVar(this, value)
fun StyleScope.setVar(cssVar: CSSVar<StylePropertyNumber>, other: CSSVar<StylePropertyNumber>, defaultValue: Number) =
    cssVar(this, other, defaultValue)

fun StyleScope.setVar(cssVar: CSSVar<StylePropertyString>, value: String) = cssVar(this, value)
fun StyleScope.setVar(cssVar: CSSVar<StylePropertyString>, other: CSSVar<StylePropertyString>, defaultValue: String) =
    cssVar(this, other, defaultValue)

class ScopedCSSVar<T : StylePropertyValue>(
    private val scope: StyleScope,
    name: String,
    fallbackValue: (() -> T)? = null,
) : CSSVar<T>(name, fallbackValue) {
    operator fun invoke(value: T) = invoke(scope, value)
    operator fun invoke(other: CSSVar<T>) = invoke(scope, other)
    operator fun invoke(other: CSSVar<T>, defaultValue: T) = invoke(scope, other, defaultValue)
}

class CSSVarProperty<T : StylePropertyValue>(name: String = generateId()) : ReadWriteProperty<StyleScope, T> {

    private val prefixName = if (name.startsWith("--")) name else "--$name"

    private val noPrefixName = if (name.startsWith("--")) name.substring(2) else name

    override fun getValue(thisRef: StyleScope, property: KProperty<*>) = "var($prefixName)".unsafeCast<T>()

    override fun setValue(thisRef: StyleScope, property: KProperty<*>, value: T) {
        thisRef.variable(variableName(thisRef), value)
    }

    private fun variableName(scope: StyleScope) = if (scope is CSSBuilder) noPrefixName else prefixName
}
