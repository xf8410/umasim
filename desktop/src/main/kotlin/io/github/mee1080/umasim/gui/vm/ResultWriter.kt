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
package io.github.mee1080.umasim.gui.vm

import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class ResultWriter {

    companion object {
        private const val OUTPUT_DIR = "result"
    }

    private val fileNameFormatter = SimpleDateFormat("yyyyMMddHHmmss")

//    fun output(
//        chara: Chara,
//        support: List<SupportCard>,
//        option: FactorBasedActionSelector.Option,
//        count: Int,
//        turn: Int,
//        summaries: List<Summary>,
//    ): File {
//        val date = Date()
//        val file = generateFile(date)
//        file.printWriter(Charsets.UTF_8).use { writer ->
//            val evaluator = Evaluator(summaries)
//            writer.println(
//                """
//                赛马娘育成模拟器
//                模拟执行结果
//
//                程序版本: ${Constants.VERSION}
//                実行日時: ${SimpleDateFormat("yyyy/MM/dd HH:mm:ss").format(date)}
//                模拟次数: $count
//
//                育成角色:
//                ${chara.name} (☆${chara.rarity} 覚醒${chara.rank})
//
//                支援卡:
//                ${support.getOrNull(0)?.let { "${it.name} (上限解放${it.talent})" } ?: "无"}
//                ${support.getOrNull(1)?.let { "${it.name} (上限解放${it.talent})" } ?: "无"}
//                ${support.getOrNull(2)?.let { "${it.name} (上限解放${it.talent})" } ?: "无"}
//                ${support.getOrNull(3)?.let { "${it.name} (上限解放${it.talent})" } ?: "无"}
//                ${support.getOrNull(4)?.let { "${it.name} (上限解放${it.talent})" } ?: "无"}
//                ${support.getOrNull(5)?.let { "${it.name} (上限解放${it.talent})" } ?: "无"}
//
//                回合数:
//                $turn
//
//                AI設定:
//                  速度 ${option.speedFactor}
//                  耐力 ${option.staminaFactor}
//                  力量　 ${option.powerFactor}
//                  根性　　 ${option.gutsFactor}
//                  智力　　 ${option.wisdomFactor}
//                  技能Pt ${option.skillPtFactor}
//                  体力　　 ${option.hpFactor}
//                  干劲　 ${option.motivationFactor}
//
//                実行結果:
//                　,速度,耐力,力量,根性,智力,技能Pt,合计
//                平均, ${evaluator.average().joinToString(", ")}, ${evaluator.averageSum()}
//                50%上侧平均, ${evaluator.upper(0.5).joinToString(", ")}, ${evaluator.upperSum(0.5)}
//                前20%平均, ${evaluator.upper(0.2).joinToString(", ")}, ${evaluator.upperSum(0.2)}
//                5%上侧平均, ${evaluator.upper(0.05).joinToString(", ")}, ${evaluator.upperSum(0.05)}
//
//                行動回数平均:
//                　,合計,友情0,友情1,友情2,友情3,友情4,友情5
//                速度, ${evaluator.trainingCount(StatusType.SPEED).joinToString(", ")}
//                耐力, ${evaluator.trainingCount(StatusType.STAMINA).joinToString(", ")}
//                力量, ${evaluator.trainingCount(StatusType.POWER).joinToString(", ")}
//                根性, ${evaluator.trainingCount(StatusType.GUTS).joinToString(", ")}
//                智力, ${evaluator.trainingCount(StatusType.WISDOM).joinToString(", ")}
//                休息, ${evaluator.averageSleepCount()}
//                外出, ${evaluator.averageOutingCount()}
//            """.trimIndent()
//            )
//        }
//        return file
//    }

    @Synchronized
    private fun generateFile(date: Date): File {
        var file = File(OUTPUT_DIR, "result_${fileNameFormatter.format(date)}.txt")
        if (file.exists()) {
            for (i in 1..1000) {
                file = File(OUTPUT_DIR, "result_${fileNameFormatter.format(date)}_$i.txt")
                if (!file.exists()) break
            }
            if (file.exists()) throw IllegalStateException()
        }
        if (!file.parentFile.exists() && !file.parentFile.mkdirs()) throw IllegalStateException()
        if (!file.createNewFile()) throw IllegalStateException()
        return file
    }
}