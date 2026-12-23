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
/*
 * This file was ported from uma-clock-emu by Romulus Urakagi Tsai(@urakagi)
 * https://github.com/urakagi/uma-clock-emu
 */
package io.github.mee1080.umasim.race.calc2

import io.github.mee1080.umasim.race.data.*
import io.github.mee1080.umasim.race.data2.approximateConditions
import kotlin.math.*
import kotlin.random.Random
import kotlin.random.nextInt

class RaceCalculator(
    private val system: SystemSetting,
) {

    fun simulate(setting: RaceSetting): Pair<RaceSimulationResult, RaceState> {
        val state = setting.initializeState()
        val result = state.progressRace()
        return result to state
    }

    private fun RaceSetting.initializeState(isVirtualLeader: Boolean = false): RaceState {
        val invokedSkills = invokeSkills()
        val gateCount = track.gateCount
        val gateNumber = when (umaStatus.gateNumber) {
            0 -> Random.nextInt(1..gateCount)
            -1 -> Random.nextInt(1..((3..6).maxBy { gateNumberToPostNumber[it][gateCount] <= 3 }))
            -2 -> Random.nextInt(((6..12).maxBy { gateNumberToPostNumber[it][gateCount] >= 6 })..gateCount)
            else -> umaStatus.gateNumber
        }
        val initialLane = gateNumber * horseLane + track.initialLaneAdjuster
        val simulationState = RaceSimulationState(
            currentLane = initialLane,
            targetLane = initialLane,
            invokedSkills = invokedSkills,
            postNumber = gateNumberToPostNumber[gateNumber][gateCount],
            position = -trackDetail.runUp.toDouble(),
            startTime = if (trackDetail.runUp > 0) 100000.0 else 0.0,
        )
        val settingWithPassive = applyPassive(system, simulationState)
        simulationState.passiveTriggered = settingWithPassive.passiveBonus.skills.size
//        settingWithPassive.passiveBonus.skills.forEach {
//            simulationState.coolDownMap[it.invoke.coolDownId] = 0
//        }

        val virtualLeader = if (!isVirtualLeader && positionKeepMode == PositionKeepMode.VIRTUAL) {
            copy(umaStatus = virtualLeader, positionKeepMode = PositionKeepMode.SPEED_UP).initializeState(true)
        } else null
        val state = RaceState(settingWithPassive, simulationState, system, virtualLeader)
        val simulation = state.simulation
        if (!state.setting.fixRandom) {
            simulation.startDelay = Random.nextDouble() * 0.1
        }

        state.triggerStartSkills()

        // initTemptation
        if (Random.nextDouble() * 100.0 < state.setting.temptationRate) {
            simulation.temptationSection = 1 + Random.nextInt(8)
        }
        simulation.isStartDash = true
        simulation.delayTime = simulation.startDelay
        simulation.sp = state.setting.spMax
        simulation.sectionTargetSpeedRandoms = state.initSectionTargetSpeedRandoms()

        approximateConditions.forEach { entry ->
            simulation.specialState[entry.key] = entry.value.valueOnStart
        }

        simulation.forceInSpeed = Random.nextDouble(0.1) * forceInFixed[umaStatus.style]!!

        if (!isVirtualLeader) {
            debuffCounts.forEach { (type, count) ->
                if (type.distanceType != null && type.distanceType != trackDetail.distanceType) return@forEach
                val range = when (type.trigger) {
                    is DebuffTrigger.RandomInPhase -> {
                        getPhaseStartEnd(type.trigger.phase)
                    }

                    is DebuffTrigger.RandomLaterHalf -> {
                        trackDetail.distance / 2.0 to trackDetail.distance.toDouble()
                    }

                    else -> null
                }
                if (range != null) {
                    repeat(count) {
                        val position = Random.nextDouble(range.first, range.second)
                        simulation.debuffTriggers += position to type
                    }
                }
            }
        }

        return state
    }

}

private fun RaceSetting.invokeSkills(): List<InvokedSkill> {
    val invokeRate = if (skillActivateAdjustment != SkillActivateAdjustment.NONE) 100.0 else skillActivateRate
    return buildList {
        umaStatus.hasSkills.map {
            if (it.rarity == "unique") {
                it.applyLevel(umaStatus.uniqueLevel)
            } else it
        }.forEach { skill ->
            val calculatedConditions = CalculatedConditions()
            if (skill.activateLot == 0 || Random.nextDouble() * 100 < invokeRate) {
                skill.invokes.forEach { invoke ->
                    add(
                        InvokedSkill(
                            skill,
                            invoke,
                            checkCondition(skill, invoke.preConditions, this@invokeSkills, calculatedConditions),
                            checkCondition(skill, invoke.conditions, this@invokeSkills, calculatedConditions),
                        )
                    )
                }
            }
        }
    }
}

private fun RaceSetting.applyPassive(system: SystemSetting, simulation: RaceSimulationState): RaceSettingWithPassive {
    var passiveBonus = PassiveBonus()
    val stateForCheck = RaceState(RaceSettingWithPassive(this, passiveBonus), simulation, system, null)
    if (simulation.invokedSkills.any { it.invoke.isIgnorePopularity && it.check(stateForCheck) }) {
        simulation.ignorePopularity = true
    }
    simulation.invokedSkills.forEach { skill ->
        if (skill.invoke.isPassive && skill.check(stateForCheck)) {
            passiveBonus = passiveBonus.add(stateForCheck, skill)
        }
    }
    return RaceSettingWithPassive(this, passiveBonus)
}

private fun RaceState.triggerStartSkills() {
    val skills = mutableListOf<TriggeredSkill>()
    setting.passiveBonus.skills.forEach { skill ->
        if (!skill.invoke.isStart && !simulation.coolDownMap.containsKey(skill.invoke.coolDownId)) {
            skills += triggerSkill(skill)
            simulation.coolDownMap[skill.invoke.coolDownId] = 0
        }
    }
    simulation.invokedSkills.forEach { skill ->
        if (skill.invoke.isStart && !simulation.coolDownMap.containsKey(skill.invoke.coolDownId)) {
            simulation.startDelay *= skill.invoke.startMultiply(this)
            simulation.startDelay += skill.invoke.startAdd(this)
            skills += triggerSkill(skill)
            simulation.coolDownMap[skill.invoke.coolDownId] = 0
        }
    }
    simulation.frames += RaceFrame(
        speed = 0.0,
        sp = setting.spMax,
        startPosition = simulation.position,
        currentLane = simulation.currentLane,
        triggeredSkills = skills,
        paceMakerFrame = paceMaker?.simulation?.frames?.lastOrNull(),
    )
}

private fun RaceState.initSectionTargetSpeedRandoms(): Map<Int, Double> {
    return (currentSection..24).associateWith {
        val max = (setting.modifiedWisdom / 5500.0) *
                log10(setting.modifiedWisdom * 0.1) * 0.01
        if (setting.fixRandom) {
            max - 0.00325
        } else {
            max + Random.nextDouble() * -0.0065
        }
    }
}

private fun RaceState.progressRace(): RaceSimulationResult {
    while (simulation.position < setting.courseLength) {
        if (updateFrame()) break
    }
    return goal()
}

private fun RaceState.updateFrame(): Boolean {
    if (simulation.frameElapsed > 5000 || simulation.position >= setting.courseLength) {
        return true
    }
    paceMaker?.updateFrame()
    simulation.startPosition = simulation.position
    val startSp = simulation.sp
    var frame = RaceFrame(
        speed = simulation.totalSpeed,
        sp = simulation.sp,
        startPosition = simulation.startPosition,
        currentLane = simulation.currentLane,
        temptation = simulation.isInTemptation,
        positionKeepState = simulation.positionKeepState,
        downSlopeMode = simulation.isInDownSlopeMode,
        leadCompetition = inLeadCompetition,
        competeFight = simulation.competeFight,
        conservePower = isInConservePower,
        positionCompetition = simulation.positionCompetition,
        staminaKeep = simulation.staminaKeep,
        secureLead = simulation.secureLead,
        staminaLimitBreak = simulation.staminaLimitBreak,
        fullSpurt = simulation.fullSpurt,
        fullSpurtTargetSpeed = fullSpurtTargetSpeed,
        fullSpurtCurrentSpeed = simulation.fullSpurtCurrentSpeed,
        paceMakerFrame = paceMaker?.simulation?.frames?.lastOrNull(),
    )
    // 每1秒判定
    val changeSecond = simulation.frameElapsed % framePerSecond == framePerSecond - 1
    val currentSection = currentSection

    // 判定是否进入或结束下坡模式
    if (isInSlopeDown() && !setting.fixRandom) {
        // 由于是每隔1秒，检查这一帧是否包含整数秒
        if (changeSecond) {
            if (simulation.downSlopeModeStart == null) {
                if (Random.nextDouble() < setting.modifiedWisdom * 0.0004) {
                    simulation.downSlopeModeStart = simulation.frameElapsed
                }
            } else {
                if (Random.nextDouble() < 0.2) {
                    simulation.downSlopeModeStart = null
                }
            }
        }
    } else {
        simulation.downSlopeModeStart = null
    }

    // 挂起处理
    if (simulation.isInTemptation) {
        // 挂起结束判定
        val temptationDuration =
            (simulation.frameElapsed - simulation.temptationModeStart!!) * secondPerFrame
        val prevTemptationDuration =
            (simulation.frameElapsed - 1 - simulation.temptationModeStart!!) * secondPerFrame
        repeat(3) {
            val j = it * 3 + 3
            if (prevTemptationDuration < j && temptationDuration >= j) {
                if (Random.nextDouble() < 0.55) {
                    simulation.temptationModeEnd = simulation.frameElapsed
                }
            }
        }
        if (temptationDuration >= 12) {
            simulation.temptationModeEnd = simulation.frameElapsed
        }
    }

    val triggeredDebuffs = mutableListOf<DebuffType>()

    // 挂起开始
    if (simulation.temptationSection > 0 && currentSection == simulation.temptationSection) {
        simulation.temptationModeStart = simulation.frameElapsed
        simulation.temptationSection = -1
        setting.debuffCounts.forEach { (type, count) ->
            if (type.trigger is DebuffTrigger.Temptation && type.trigger.phase == currentPhase) {
                repeat(count) {
                    simulation.sp -= setting.spMax * type.value / 10000.0
                    triggeredDebuffs += type
                }
            }
        }
    }

    // 保持位置
    if (currentSection <= 10) {
        applyPositionKeep()
    } else if (currentSection == 11) {
        simulation.positionKeepState = PositionKeepState.NONE
    }

    // 减益判定
    val debuffs = simulation.debuffTriggers.filter { it.first <= simulation.startPosition }
    debuffs.forEach { (pos, type) ->
        if (simulation.currentTime >= 5.0) {
            simulation.sp -= setting.spMax * type.value / 10000.0
            triggeredDebuffs += type
        }
        simulation.debuffTriggers.remove(pos to type)
    }

    // 位置争夺
    if (simulation.leadCompetitionStart == null && setting.basicRunningStyle == Style.NIGE && simulation.position >= system.leadCompetitionPosition) {
        simulation.leadCompetitionStart = simulation.frameElapsed
    }

    // 追比
    if (simulation.competeFight) {
        // HP在5%以下时结束
        if (simulation.sp <= 0.05 * setting.spMax) {
            simulation.competeFight = false
            simulation.competeFightEnd = simulation.frameElapsed
        }
    } else {
        // 最终直线上HP15%以上可发动，近似为每1秒以一定概率发动
        if (changeSecond && simulation.frameElapsed >= framePerSecond * 2 - 1 && isInFinalStraight() && simulation.sp >= 0.15 * setting.spMax && Random.nextDouble() < system.competeFightRate) {
            simulation.competeFight = true
            simulation.competeFightStart = simulation.frameElapsed
        }
    }

    if (currentSection in 11..15) {
        // 位置调整/保存耐力
        if (simulation.frameElapsed >= simulation.positionCompetitionNextFrame) {
            if (simulation.positionCompetition) {
                // 位置调整结束后有2秒冷却时间
                simulation.positionCompetition = false
                simulation.positionCompetitionNextFrame = simulation.frameElapsed + framePerSecond * 2
            } else if (!simulation.staminaKeep) {
                applyPositionCompetition()
            }
        }

        // 确保领先
        if (simulation.frameElapsed >= simulation.secureLeadNextFrame) {
            if (simulation.secureLead) {
                // 确保领先结束后有2秒冷却时间
                simulation.secureLead = false
                simulation.secureLeadNextFrame = simulation.frameElapsed + framePerSecond * 2
            } else if (setting.runningStyle != Style.OI) {
                if (Random.nextDouble() < system.secureLeadRate) {
                    // 确保领先发生时在2秒后结束
                    simulation.secureLead = true
                    simulation.secureLeadNextFrame = simulation.frameElapsed + framePerSecond * 2
                    simulation.sp -= setting.secureLeadStamina
                } else {
                    // 未发生时2秒后重新判定
                    simulation.secureLeadNextFrame = simulation.frameElapsed + framePerSecond * 2
                }
            }
        }
    } else if (currentSection == 16) {
        simulation.positionCompetition = false
        if (simulation.staminaKeep) {
            simulation.staminaKeepDistance += simulation.position - simulation.staminaKeepStart
            simulation.staminaKeep = false
        }
        simulation.secureLead = false
    }

    // 耐力较量
    if (setting.courseLength > 2100 && !simulation.staminaLimitBreak) {
        if (simulation.currentSpeed >= setting.maxSpurtSpeed) {
            simulation.staminaLimitBreak = true
        }
    }

    // 全速冲刺
    if (!simulation.fullSpurt && setting.umaStatus.speed > 2000 && simulation.currentSpeed >= setting.maxSpurtSpeed) {
        simulation.fullSpurt = true
        simulation.invokedSkills.forEach {
            if (it.invoke.isRunAtFullSpeedRandom) {
                simulation.fullSpurtRandomPosition[it.skill.id] =
                    Random.nextDouble(simulation.position, setting.courseLength.toDouble())
            }
        }
    }

    val frameTargetSpeed = targetSpeed + fullSpurtTargetSpeed
    val frameAcceleration = acceleration + fullSpurtAcceleration
    move(secondPerFrame)
    frame = frame.copy(
        movement = simulation.position - simulation.startPosition,
        consume = simulation.sp - startSp,
        targetSpeed = frameTargetSpeed,
        acceleration = frameAcceleration,
        triggeredDebuffs = triggeredDebuffs,
    )
    simulation.frameElapsed++

    if (simulation.startPosition < 0.0 && simulation.position >= 0.0) {
        val excessTime = simulation.position / simulation.totalSpeed
        simulation.startTime = simulation.frameElapsed * secondPerFrame - excessTime
    }

    // 进入终盘
    if (currentPhase == 1 && getPhase(simulation.position) == 2) {
        // 最后冲刺计算
        simulation.spurtParameters = calcSpurtParameter()

        // 脚色十分
        applyConservePower()
    }

    if (simulation.position >= setting.courseLength) {
        return true
    }

    // 技能条件近似
    if (changeSecond) {
        approximateConditions.forEach { entry ->
            simulation.specialState[entry.key] = entry.value.update(this, simulation.specialState[entry.key] ?: 0)
        }
    }

    // Calculate target speed of next frame and do heal/fatigue
    val skillTriggered = checkSkillTrigger()
    val spurtParameters = simulation.spurtParameters
    val spurting =
        spurtParameters != null && simulation.position + spurtParameters.distance >= setting.courseLength

    // Remove overtime skills
    val endedSkills = simulation.operatingSkills.filter { operatingSkill ->
        val duration = operatingSkill.duration
        (simulation.frameElapsed - operatingSkill.startFrame) * secondPerFrame > duration
    }
    simulation.operatingSkills.removeAll(endedSkills)

    // 变道
    applyMoveLane()

    frame = frame.copy(
        triggeredSkills = skillTriggered,
        endedSkills = endedSkills,
        operatingSkills = simulation.operatingSkills.toList(),
        spurting = spurting,
    )
    simulation.frames += frame
    return false
}

private fun RaceState.move(elapsedTime: Double) {
    if (simulation.delayTime > 0.0) {
        simulation.delayTime -= elapsedTime
    }
    if (simulation.delayTime <= 0.0) {
        var timeAfterDelay = elapsedTime
        if (simulation.delayTime < 0.0) {
            timeAfterDelay = abs(simulation.delayTime)
            simulation.delayTime = 0.0
        }

        updateSelfSpeed(elapsedTime /* NOT timeAfterDelay!! */)
        val moveLength = simulation.totalSpeed * timeAfterDelay
        val cornerLoss = currentCorner?.let {
            moveLength / it.length / 4 * 2 * PI * simulation.currentLane
        } ?: 0.0

        // 计算移动距离及耐力消耗
        simulation.position += moveLength - cornerLoss
        simulation.sp -= calcConsumePerSecond() * elapsedTime

        this.updateStartDash()
    }
}

private fun RaceState.updateSelfSpeed(elapsedTime: Double) {
    val targetSpeed = targetSpeed
    var newSpeed = if (simulation.currentSpeed < targetSpeed) {
        min(simulation.currentSpeed + elapsedTime * acceleration, targetSpeed)
    } else {
        max(simulation.currentSpeed + elapsedTime * deceleration, targetSpeed)
    }
    if (simulation.isStartDash && newSpeed > setting.v0) {
        newSpeed = setting.v0
    }
    newSpeed = max(min(newSpeed, maxSpeed), vMin)

    // TODO 区块
    // newSpeed = 前方赛马娘的0.988倍(0m)～1.0倍(2m)

    newSpeed -= simulation.speedDebuff
    val speedModification = simulation.operatingSkills.sumOf {
        // 减速技能的当前速度降低部分
        it.currentSpeed
    }
    simulation.speedDebuff = speedModification
    newSpeed += speedModification
    simulation.currentSpeed = newSpeed

    if (simulation.fullSpurt) {
        val fullSpurtTargetSpeed = fullSpurtTargetSpeed
        var newFullSpurtSpeed = if (simulation.fullSpurtCurrentSpeed < fullSpurtTargetSpeed) {
            min(simulation.fullSpurtCurrentSpeed + elapsedTime * fullSpurtAcceleration, fullSpurtTargetSpeed)
        } else {
            max(simulation.fullSpurtCurrentSpeed + elapsedTime * deceleration, fullSpurtTargetSpeed)
        }
        newFullSpurtSpeed = max(newFullSpurtSpeed, 0.0)
        simulation.fullSpurtCurrentSpeed = newFullSpurtSpeed
    }
}

private fun RaceState.updateStartDash() {
    if (simulation.isStartDash && simulation.totalSpeed >= setting.v0) {
        simulation.isStartDash = false
    }
}

fun RaceState.calcSpurtParameter(): SpurtParameters {
    val maxDistance = setting.trackDetail.distance - simulation.position
    val spurtDistance = calcSpurtDistance(setting.maxSpurtSpeed)
    val totalConsume = calcRequiredSp(setting.maxSpurtSpeed)
    if (spurtDistance >= maxDistance) {
        if (simulation.position <= (setting.courseLength * 2.0) / 3 + 5) {
            if (simulation.spurtParameters == null) {
                simulation.maxSpurt = true
            }
        }
        return SpurtParameters(
            distance = maxDistance,
            speed = setting.maxSpurtSpeed,
            spDiff = simulation.spurtParameters?.spDiff ?: (simulation.sp - totalConsume),
        )
    }
    // SP不足时的处理
    val totalConsumeV3 = calcRequiredSp(setting.v3)
    val excessSp = simulation.sp - totalConsumeV3
    if (excessSp < 0) {
        return SpurtParameters(
            distance = 0.0,
            speed = setting.v3,
            spDiff = simulation.spurtParameters?.spDiff ?: (simulation.sp - totalConsume),
        )
    }
    val candidates = ((setting.v3 * 10).toInt()..(setting.maxSpurtSpeed * 10 - 1).toInt()).map {
        val v = it * 0.1
        val distanceV = min(maxDistance, calcSpurtDistance(v))
        SpurtParameters(
            distance = distanceV,
            speed = v,
            spDiff = simulation.spurtParameters?.spDiff ?: (simulation.sp - totalConsume),
            time = distanceV / v + (maxDistance - distanceV) / setting.v3,
        )
    }.sortedBy { it.time }
    for (candidate in candidates) {
        if (setting.fixRandom) return candidate
        if (Random.nextDouble() * 100.0 < 15.0 + 0.05 * setting.modifiedWisdom) return candidate
    }
    return candidates.last()
}

fun RaceState.calcSpurtDistance(v: Double): Double {
    return (
            (simulation.sp -
                    ((setting.courseLength - simulation.position - 60) *
                            20 *
                            spConsumptionCoef[setting.trackDetail.surface]!![
                                setting.track.surfaceCondition
                            ]!! *
                            setting.spurtSpCoef *
                            (setting.v3 - setting.baseSpeed + 12).pow(2)) /
                    144 /
                    setting.v3) /
                    (20 *
                            spConsumptionCoef[setting.trackDetail.surface]!![
                                setting.track.surfaceCondition
                            ]!! *
                            setting.spurtSpCoef *
                            ((v - setting.baseSpeed + 12).pow(2) / 144 / v -
                                    (setting.v3 - setting.baseSpeed + 12).pow(2) / 144 / setting.v3)) +
                    60
            )
}

private fun RaceState.goal(): RaceSimulationResult {
    val excessTime = (simulation.position - setting.courseLength) / simulation.totalSpeed
    val raceTime = simulation.frameElapsed * secondPerFrame - excessTime
    val raceTimeWithoutRunUp = raceTime - simulation.startTime
    val raceTimeDelta = raceTimeWithoutRunUp - setting.trackDetail.finishTimeMax / 1.18
    val competeFightFrame = (simulation.competeFightEnd ?: simulation.frameElapsed) -
            (simulation.competeFightStart ?: simulation.frameElapsed)
    return RaceSimulationResult(
        raceTime = raceTime,
        raceTimeDelta = raceTimeDelta,
        raceTimeWithoutRunUp = raceTimeWithoutRunUp,
        maxSpurt = simulation.maxSpurt,
        spDiff = simulation.spurtParameters?.spDiff ?: 0.0,
        positionCompetitionCount = simulation.positionCompetitionCount,
        staminaKeepDistance = simulation.staminaKeepDistance,
        competeFightFinished = simulation.competeFightEnd == null && simulation.competeFightStart != null,
        competeFightTime = competeFightFrame * secondPerFrame,
        goalSp = simulation.sp,
    )
}

private fun RaceState.applyConservePower() {
    val base = setting.conservePowerAccelerationBase
    if (base == 0.0) return
    val activityCoef = when {
        simulation.hasTemptation -> 0.8
        simulation.hasLeadCompetition -> 0.98
        else -> 1.0
    }
    simulation.conservePowerAcceleration = base * activityCoef
    simulation.conservePowerStart = simulation.frameElapsed
}

fun RaceState.applyPositionCompetition() {
    val requiredSp = calcRequiredSpInPhase2()
    if (simulation.sp < requiredSp * Random.nextDouble(1.035, 1.04) && Random.nextDouble() < system.staminaKeepRate) {
        // 持久力温存
        simulation.staminaKeep = true
        simulation.staminaKeepStart = simulation.position
        simulation.positionCompetitionNextFrame = Int.MAX_VALUE
    } else {
        if (simulation.staminaKeep) {
            simulation.staminaKeepDistance += simulation.position - simulation.staminaKeepStart
            simulation.staminaKeep = false
        }
        if (Random.nextDouble() < system.positionCompetitionRate) {
            // 2秒间站位调整
            simulation.positionCompetition = true
            simulation.positionCompetitionNextFrame = simulation.frameElapsed + framePerSecond * 2
            simulation.sp -= setting.positionCompetitionStamina
            simulation.positionCompetitionCount++
        } else {
            // 2秒后重新判定
            simulation.positionCompetition = false
            simulation.positionCompetitionNextFrame = simulation.frameElapsed + framePerSecond * 2
        }
    }
}

fun RaceState.applyMoveLane() {
    if (setting.trackDetail.corners.isEmpty()) return

    val currentLane = simulation.currentLane

    // 最终弯道/最终直线的目标赛道计算
    if (simulation.extraMoveLane < 0.0 && isAfterFinalCornerOrInFinalStraight) {
        simulation.extraMoveLane =
            min(currentLane / 0.1, setting.trackDetail.maxLaneDistance) * 0.5 + Random.nextDouble(0.1)
    }

    // 固定模式（危险回避）
    val fixLane = simulation.operatingSkills.any { it.fixLane }

    // 超越模式
    val overtake = (simulation.specialState["overtake"] ?: 0) > 0

    // 横向阻挡
    val sideBlocked = (simulation.specialState["blocked_side"] ?: 0) > 0

    // 目标赛道计算
    simulation.targetLane = when {
        fixLane -> 9.5 * horseLane

        // 超越模式时，视为从内侧起向外1人的位置
        overtake -> maxOf(simulation.targetLane, horseLane, simulation.extraMoveLane)

        simulation.sp <= 0.0 -> currentLane
        simulation.positionKeepState == PositionKeepState.PACE_DOWN -> 0.18
        simulation.extraMoveLane > currentLane -> simulation.extraMoveLane
        currentPhase <= 1 && !sideBlocked -> max(0.0, currentLane - 0.05)
        else -> currentLane
    }

    if ((sideBlocked && simulation.targetLane < currentLane) || abs(simulation.targetLane - currentLane) < 0.00001) {
        simulation.laneChangeSpeed = 0.0
    } else {
        val targetSpeed = if (simulation.position < setting.trackDetail.moveLanePoint) {
            setting.baseLaneChangeTargetSpeed * (1 + currentLane / setting.trackDetail.maxLaneDistance * 0.05)
        } else setting.baseLaneChangeTargetSpeed
        // 忽略终盘的名次系数

        simulation.laneChangeSpeed = min(simulation.laneChangeSpeed + laneChangeAccelerationPerFrame, targetSpeed)

        val actualSpeed = min(simulation.laneChangeSpeed + simulation.operatingSkills.sumOf { it.laneChangeSpeed }, 0.6)
        if (simulation.targetLane > currentLane) {
            simulation.currentLane = min(simulation.targetLane, currentLane + actualSpeed)
        } else {
            simulation.currentLane =
                max(simulation.targetLane, currentLane - actualSpeed * (1.0 + currentLane))
        }
    }
}

fun RaceState.applyPositionKeep() {
    when (setting.positionKeepMode) {
        PositionKeepMode.NONE -> return

        PositionKeepMode.APPROXIMATE -> {
            if (simulation.positionKeepState == PositionKeepState.NONE) {
                if (simulation.frameElapsed < simulation.positionKeepNextFrame) return
                if (paceDownModeSetting.getOrElse(currentSection) { false }) {
                    simulation.positionKeepState = PositionKeepState.PACE_DOWN
                    simulation.positionKeepExitPosition =
                        simulation.position + floor(setting.sectionLength) * (if (setting.oonige) 3 else 1)
                } else {
                    simulation.positionKeepNextFrame += framePerSecond * 2
                }
            } else {
                if (simulation.position >= simulation.positionKeepExitPosition) {
                    simulation.positionKeepState = PositionKeepState.NONE
                    simulation.positionKeepNextFrame += framePerSecond * 3
                }
            }
        }

        PositionKeepMode.VIRTUAL -> {
            val paceMaker = paceMaker ?: return
            val behind = paceMaker.simulation.startPosition - simulation.startPosition
            val myStyle = setting.basicRunningStyle
            // 自身为领先时，逃马与先行总是如此，差行与追马在中盘以后时，自身成为领跑者
            val paceMakerIsSelf = behind <= 0 && (myStyle <= Style.SEN || currentPhase >= 1)
            val paceMakerStyle = paceMaker.setting.basicRunningStyle
            when (simulation.positionKeepState) {
                PositionKeepState.NONE -> {
                    if (simulation.frameElapsed < simulation.positionKeepNextFrame) return
                    if (behind > 0 && paceMakerStyle > myStyle) {
                        simulation.positionKeepState = PositionKeepState.PACE_UP_EX
                    } else if (myStyle == Style.NIGE) {
                        if (behind <= 0) {
                            val threshold = when {
                                setting.oonige -> -17.5
                                paceMakerStyle != Style.NIGE -> -12.5
                                else -> -4.5
                            }
                            if (behind > threshold && Random.nextDouble() < setting.positionKeepSpeedUpOvertakeRate) {
                                simulation.positionKeepState = PositionKeepState.SPEED_UP
                            }
                        } else {
                            if (Random.nextDouble() < setting.positionKeepSpeedUpOvertakeRate) {
                                simulation.positionKeepState = PositionKeepState.OVERTAKE
                            }
                        }
                    } else {
                        if (behind > setting.positionKeepMaxDistance) {
                            if (Random.nextDouble() < setting.positionKeepPaceUpRate) {
                                simulation.positionKeepState = PositionKeepState.PACE_UP
                                simulation.positionKeepExitDistance = Random.nextDouble(
                                    setting.positionKeepMinDistance, setting.positionKeepMaxDistance,
                                )
                            }
                        } else if (!paceMakerIsSelf && behind < setting.positionKeepMinDistance) {
                            if (simulation.operatingSkills.all { it.totalSpeed <= 0 }) {
                                simulation.positionKeepState = PositionKeepState.PACE_DOWN
                                val max = if (currentPhase == 1) {
                                    setting.positionKeepMinDistance + 0.5 * (setting.positionKeepMaxDistance - setting.positionKeepMinDistance)
                                } else setting.positionKeepMaxDistance
                                simulation.positionKeepExitDistance = Random.nextDouble(
                                    setting.positionKeepMinDistance, max,
                                )
                            }
                        }
                    }
                    if (simulation.positionKeepState == PositionKeepState.NONE) {
                        simulation.positionKeepNextFrame = simulation.frameElapsed + framePerSecond * 3
                    } else {
                        simulation.positionKeepExitPosition =
                            simulation.position + floor(setting.sectionLength) * (if (setting.oonige) 3 else 1)
                    }
                }

                PositionKeepState.SPEED_UP -> {
                    if (simulation.position >= simulation.positionKeepExitPosition) {
                        simulation.positionKeepState = PositionKeepState.NONE
                        simulation.positionKeepNextFrame = simulation.frameElapsed + framePerSecond * 3
                    } else {
                        val threshold = when {
                            setting.oonige -> -17.5
                            paceMakerStyle != Style.NIGE -> -12.5
                            else -> -4.5
                        }
                        if (behind < threshold) {
                            simulation.positionKeepState = PositionKeepState.NONE
                            simulation.positionKeepNextFrame = simulation.frameElapsed + framePerSecond * 3
                        }
                    }
                }

                PositionKeepState.OVERTAKE -> {
                    if (simulation.position >= simulation.positionKeepExitPosition) {
                        simulation.positionKeepState = PositionKeepState.NONE
                        simulation.positionKeepNextFrame = simulation.frameElapsed + framePerSecond * 3
                    } else {
                        val threshold = if (setting.oonige) -27.5 else -10.0
                        if (behind < threshold) {
                            simulation.positionKeepState = PositionKeepState.NONE
                            simulation.positionKeepNextFrame = simulation.frameElapsed + framePerSecond * 3
                        }
                    }
                }

                PositionKeepState.PACE_UP -> {
                    if (simulation.position >= simulation.positionKeepExitPosition) {
                        simulation.positionKeepState = PositionKeepState.NONE
                        simulation.positionKeepNextFrame = simulation.frameElapsed + framePerSecond * 3
                    } else {
                        if (behind < simulation.positionKeepExitDistance) {
                            simulation.positionKeepState = PositionKeepState.NONE
                            simulation.positionKeepNextFrame = simulation.frameElapsed + framePerSecond * 3
                        }
                    }
                }

                PositionKeepState.PACE_DOWN -> {
                    if (simulation.position >= simulation.positionKeepExitPosition) {
                        simulation.positionKeepState = PositionKeepState.NONE
                        simulation.positionKeepNextFrame = simulation.frameElapsed + framePerSecond * 3
                    } else {
                        if (
                            paceMakerIsSelf ||
                            behind > simulation.positionKeepExitDistance ||
                            simulation.operatingSkills.any { it.totalSpeed > 0 }
                        ) {
                            simulation.positionKeepState = PositionKeepState.NONE
                            simulation.positionKeepNextFrame = simulation.frameElapsed + framePerSecond * 3
                        }
                    }
                }

                PositionKeepState.PACE_UP_EX -> {
                    if (simulation.position >= simulation.positionKeepExitPosition) {
                        simulation.positionKeepState = PositionKeepState.NONE
                        simulation.positionKeepNextFrame = simulation.frameElapsed + framePerSecond * 3
                    } else {
                        if (behind <= 0) {
                            simulation.positionKeepState = PositionKeepState.NONE
                            simulation.positionKeepNextFrame = simulation.frameElapsed + framePerSecond * 3
                        }
                    }
                }
            }
        }

        PositionKeepMode.SPEED_UP -> {
            if (simulation.positionKeepState == PositionKeepState.NONE) {
                if (simulation.frameElapsed < simulation.positionKeepNextFrame) return
                if (Random.nextInt(100) < setting.positionKeepRate && Random.nextDouble() < setting.positionKeepSpeedUpOvertakeRate) {
                    simulation.positionKeepState = PositionKeepState.SPEED_UP
                    simulation.positionKeepExitPosition =
                        simulation.position + floor(setting.sectionLength) * (if (setting.oonige) 3 else 1)
                } else {
                    simulation.positionKeepNextFrame = simulation.frameElapsed + framePerSecond * 3
                }
            } else {
                if (simulation.position >= simulation.positionKeepExitPosition) {
                    simulation.positionKeepState = PositionKeepState.NONE
                    simulation.positionKeepNextFrame = simulation.frameElapsed + framePerSecond * 3
                }
            }
        }
    }
}