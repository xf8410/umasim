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
@file:Suppress("unused")

package io.github.mee1080.umasim.web.components.atoms

import androidx.compose.runtime.Composable
import io.github.mee1080.umasim.web.components.lib.*
import org.jetbrains.compose.web.attributes.ATarget
import org.jetbrains.compose.web.attributes.AttrsScope
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.css.CSSColorValue
import org.jetbrains.compose.web.dom.AttrBuilderContext
import org.jetbrains.compose.web.dom.TagElement
import org.jetbrains.compose.web.dom.Text
import org.w3c.dom.HTMLElement

private val initializer = object {
    init {
        require("@material/web/button/elevated-button.js")
        require("@material/web/button/filled-button.js")
        require("@material/web/button/outlined-button.js")
        require("@material/web/button/text-button.js")
        require("@material/web/button/filled-tonal-button.js")
    }
}

@Composable
private fun <T : MdButtonElement> MdButton(
    type: String,
    label: String,
    icon: String? = null,
    attrs: AttrBuilderContext<T>? = null,
) {
    TagElement<T>("md-$type-button", {
        attrs?.invoke(this)
    }) {
        if (icon != null) {
            MdIcon(icon) { slot("icon") }
        }
        Text(label)
    }
}

@Composable
fun MdElevatedButton(
    label: String,
    icon: String? = null,
    attrs: AttrBuilderContext<MdElevatedButtonElement>? = null,
) {
    MdButton("elevated", label, icon, attrs)
}

@Composable
fun MdFilledButton(
    label: String,
    icon: String? = null,
    attrs: AttrBuilderContext<MdFilledButtonElement>? = null,
) {
    MdButton("filled", label, icon, attrs)
}

@Composable
fun MdEOutlinedButton(
    label: String,
    icon: String? = null,
    attrs: AttrBuilderContext<MdOutlinedButtonElement>? = null,
) {
    MdButton("outlined", label, icon, attrs)
}

@Composable
fun MdTextButton(
    label: String,
    icon: String? = null,
    attrs: AttrBuilderContext<MdTextButtonElement>? = null,
) {
    MdButton("text", label, icon, attrs)
}

@Composable
fun MdFilledTonalButton(
    label: String,
    icon: String? = null,
    attrs: AttrBuilderContext<MdFilledTonalButtonElement>? = null,
) {
    MdButton("filled-tonal", label, icon, attrs)
}

abstract external class MdButtonElement : HTMLElement
abstract external class MdElevatedButtonElement : MdButtonElement
abstract external class MdFilledButtonElement : MdButtonElement
abstract external class MdFilledTonalButtonElement : MdButtonElement
abstract external class MdOutlinedButtonElement : MdButtonElement
abstract external class MdTextButtonElement : MdButtonElement

/** Whether or not the button is disabled. */
fun AttrsScope<MdButtonElement>.disabled() = attr("disabled", "")

/** The URL that the link button points to. */
fun AttrsScope<MdButtonElement>.href(value: String) = attr("href", value)

/** Where to display the linked href URL for a link button. Common options include _blank to open in a new tab. */
fun AttrsScope<MdButtonElement>.target(value: ATarget) = attr("target", value.targetStr)

/** Whether to render the icon at the inline end of the label rather than the inline start. */
fun AttrsScope<MdButtonElement>.trailingIcon() = attr("trailing-icon", "")

/** Whether to display the icon or not. */
fun AttrsScope<MdButtonElement>.hasIcon() = attr("has-icon", "")

fun AttrsScope<MdButtonElement>.type(value: ButtonType) = attr("type", value.str)
fun AttrsScope<MdButtonElement>.value(value: String) = attr("value", value)
fun AttrsScope<MdButtonElement>.name(value: String) = attr("name", value)
fun AttrsScope<MdButtonElement>.form(value: String) = attr("form", value)

// [1] 用StyleScope的扩展函数设置CSS变量
// pros: 使用方代码量最低限度
// cons: 在StyleSheet中因故障无法设置
fun TypedStyleScope<MdElevatedButtonElement>.containerColor(value: CSSColorValue) =
    variable("--md-elevated-button-container-color", value)

// [2] 用变量保持CSS变量对象，用StyleScope的扩展属性获取CSS变量对象
// pros: 若context receiver可用，使用方代码内容与[1]同等
// cons: 为避免名称冲突，库方代码量增加
//       若不使用StyleScope的扩展属性则代码量更少，但避免名称冲突会影响使用方
val filledButtonContainerColor = CSSVar<CSSColorValue>("--md-filled-button-container-color")

val TypedStyleScope<MdFilledButtonElement>.containerColor get() = filledButtonContainerColor

// [3] 用public对象保持CSS变量对象，用StyleScope的扩展属性获取CSS变量保持对象
// pros: 使用CSS变量保持对象，可在父Element或StyleSheet中设置
//       每个变量在库侧的描述量较少
// cons: 使用方代码量略有增加
object MdFilledTonalButtonVariables {
    val containerColor = CSSVar<CSSColorValue>("--md-filled-tonal-button-container-color")
}

val TypedStyleScope<MdFilledTonalButtonElement>.variables get() = MdFilledTonalButtonVariables

// [4] 用StyleScope的扩展属性生成CSS变量对象
// pros: 每个变量的库方代码量较少
// cons: 每次都需要生成对象
val TypedStyleScope<MdOutlinedButtonElement>.buttonOutlineColor
    get() = ScopedCSSVar<CSSColorValue>(this, "--md-outlined-button-outline-color")

// [5] 在使用方指定变量名来设置CSS变量
// pros: 库方无需实现
// cons: 使用方需要调查API

// [6] 将ReadWriteProperty作为StyleScope的扩展属性添加
// pros: 每个变量的库方代码量较少
// cons: 与通常写法有差异，在顶层消耗内存
var TypedStyleScope<MdTextButtonElement>.labelTextColor by CSSVarProperty<CSSColorValue>("--md-text-button-label-text-color")
