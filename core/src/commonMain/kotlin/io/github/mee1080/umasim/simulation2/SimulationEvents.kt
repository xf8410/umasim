/*
 * Copyright 2021 mee1080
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
package io.github.mee1080.umasim.simulation2

import io.github.mee1080.umasim.data.Status
import io.github.mee1080.umasim.data.StatusType
import io.github.mee1080.umasim.data.trainingType
import io.github.mee1080.utility.applyIf
import kotlin.random.Random

open class SimulationEvents(
    val initialStatus: (status: Status) -> Status = { it }
) {
    open fun beforeSimulation(state: SimulationState): SimulationState = state
    open fun beforeAction(state: SimulationState): SimulationState = state
    open fun afterAction(state: SimulationState): SimulationState = state
}

class ApproximateSimulationEvents(
    initialStatus: (status: Status) -> Status = { it },
    private val beforeActionEvents: (status: SimulationState) -> SimulationState = { it },
) : SimulationEvents(initialStatus) {
    override fun beforeAction(state: SimulationState): SimulationState {
        val newState = beforeActionEvents(state)
        val turn = newState.turn
        return when {
            turn <= 24 -> {
                if (turn % 3 == 0) {
                    newState.addStatus(Status(4, 4, 4, 4, 4))
                } else newState
            }

            turn <= 48 -> {
                if (turn % 6 == 0) {
                    newState.addStatus(Status(4, 4, 4, 4, 4))
                } else newState
            }

            turn <= 72 -> {
                if (turn % 12 == 0) {
                    newState.addStatus(Status(4, 4, 4, 4, 4))
                } else newState
            }

            else -> newState
        }
    }
}

/**
 * 随机事件近似
 *
 * 調査結果
 * 　Grand Live事件发生数（55次育成平均）
 * 　　剧本/赛马娘（含固定）：15.9
 * 　　　固定：登场、教程、夏合宿前×2、正月×2、福引、バレ、圣诞节、感谢祭：10
 * 　　　剧本/赛马娘（随机）：5.9
 * 　　连续（主要为SSR3SR2友人编成）：12.6 → 大豊食祭实现时概率上升
 * 　　非連続：3.2
 * 　　編成外：1.7
 * 　合計33.5
 * 　非固定合計23.5
 *
 * 近似条件
 * 　事件候选
 * 　　连续全支援卡份、非连续3、编成外2、赛马娘随机5（剧本为グラライ固有因此除外）
 *
 * 　发生回合
 * 　　在夏合宿、Finals以外的2n回合（合计32次）以随机顺序发生
 * 　　不考虑事件概率提升
 *
 * 行动后事件
 *     5%的概率体力+30、技能Pt+10（大胃王）
 */
open class RandomEvents(
    state: SimulationState,
    initialStatus: (status: Status) -> Status = { it },
) : SimulationEvents(initialStatus) {

    companion object {
        private const val DEBUG = false
    }

    private val eventQueue = mutableListOf<EventEntry>()

    private val continuousEventCount = IntArray(6) { 0 }

    init {
        val supportTargets = state.member
            .mapIndexed { index, member -> index to member }
            .filter { !it.second.guest && !it.second.outingType }
        val commonEventTargets = supportTargets.map { it.first }.shuffled().take(3)
        supportTargets.forEach { (index, member) ->
            if (!member.guest && !member.outingType) {
                val type = member.card.type
                eventQueue += EventEntry.Continuous(index, type)
                eventQueue += EventEntry.Continuous(index, type)
                if (member.card.rarity >= 3) {
                    eventQueue += EventEntry.Continuous(index, type)
                }
                if (commonEventTargets.contains(index)) {
                    eventQueue += EventEntry.Common(index, type)
                }
            }
        }
        eventQueue += EventEntry.Outside
        eventQueue += EventEntry.Outside
        trainingType.forEach {
            eventQueue += EventEntry.Chara(it)
        }
        eventQueue += EventEntry.Chara(null)
        eventQueue.shuffle()
    }

    override fun beforeAction(state: SimulationState): SimulationState {
        if (DEBUG) println("events: beforeAction queue=${eventQueue.size}")
        if (eventQueue.isEmpty()) return state
        val turn = state.turn
        return if (turn % 2 == 0 && turn !in 37..40 && turn !in 60..63 && turn < 72) {
            val event = eventQueue.removeFirst()
            if (DEBUG) println("events: ${event.calcStatus(state.supportEventEffect, continuousEventCount)}")
            state.addStatus(
                event.calcStatus(state.supportEventEffect, continuousEventCount)
            ).applyIf(event.relationTarget >= 0) {
                addRelation(7, state.member[event.relationTarget])
            }
        } else state
    }

    private sealed class EventEntry(val supportEvent: Boolean, val relationTarget: Int = -1) {

        companion object {
            private val firstRandomStatus = listOf(
                Status(hp = 20), Status(hp = 10),
                Status(hp = 10, motivation = 1), Status(hp = 10, motivation = 1),
                Status(motivation = 1),
            )
            protected val randomStatus = listOf(
                Status(speed = 5), Status(stamina = 5), Status(power = 5), Status(guts = 5), Status(wisdom = 5),
                Status(skillPt = 10), Status(skillPt = 10),
                Status(hp = 20), Status(hp = 10), Status(hp = 10),
                Status(hp = 10, motivation = 1), Status(motivation = 1),
            )
            protected val finalRandomStatus = listOf(
                Status(speed = 10), Status(stamina = 10), Status(power = 10), Status(guts = 10), Status(wisdom = 10),
                Status(skillPt = 20), Status(skillPt = 20),
                Status(hp = 30), Status(hp = 20), Status(hp = 10), Status(hp = 10), Status(hp = 10),
            )
        }

        class Continuous(target: Int, val type: StatusType) : EventEntry(true, target) {
            override fun baseStatus(continuousEventCount: IntArray): Status {
                continuousEventCount[relationTarget] += 1
                return when (continuousEventCount[relationTarget]) {
                    1 -> firstRandomStatus.random().add(type to 10)
                    2 -> randomStatus.random().add(type to 15)
                    3 -> finalRandomStatus.random().add(type to 20)
                    else -> Status()
                }
            }
        }

        class Common(target: Int, val type: StatusType) : EventEntry(true, target) {
            override fun baseStatus(continuousEventCount: IntArray): Status {
                return randomStatus.random().add(type to 10)
            }
        }

        data object Outside : EventEntry(true) {
            override fun baseStatus(continuousEventCount: IntArray): Status {
                return randomStatus.random().add(trainingType.random() to 10)
            }
        }

        class Chara(val type: StatusType?) : EventEntry(false) {
            override fun baseStatus(continuousEventCount: IntArray): Status {
                return if (type == null) Status(hp = 10) else Status().add(type to 15)
            }
        }

        abstract fun baseStatus(continuousEventCount: IntArray): Status

        fun calcStatus(supportEventEffect: Int?, continuousEventCount: IntArray): Status {
            val status = baseStatus(continuousEventCount)
            return if (!supportEvent || supportEventEffect == null) status else {
                status.multiplyToInt(supportEventEffect)
            }
        }
    }

    override fun afterAction(state: SimulationState): SimulationState {
        return if (Random.nextDouble() > 0.05) state else state.addStatus(Status(hp = 30, skillPt = 10))
    }
}