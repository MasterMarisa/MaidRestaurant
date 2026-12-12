/**
 * 子世界（Sable 的 {@code SubLevel}，玩家口中的「船」）坐标抽象。
 * <p>
 * 词汇：{@code PLOT} = 子世界坐标（子世界移动/旋转时不变）；{@code WORLD} = 主世界坐标。
 * 两个方向的换算统一用 {@code logicalPose()}；交给原版寻路的坐标**必须**是 {@code PLOT}，
 * 否则 Sable 的寻路 mixin 会换算错、女仆一格都不动——详见 docs/project-structure.md §5.5。
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
package com.mastermarisa.maid_restaurant.core.ship;

import net.minecraft.MethodsReturnNonnullByDefault;

import javax.annotation.ParametersAreNonnullByDefault;