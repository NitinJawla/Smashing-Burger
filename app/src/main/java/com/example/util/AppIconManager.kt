package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import com.example.R

enum class AppIconOption(
    val id: String,
    val label: String,
    val subtitle: String,
    val aliasClassName: String,
    @DrawableRes val previewRes: Int
) {
    CLASSIC(
        id = "classic",
        label = "Classic Dark",
        subtitle = "Charcoal & Gold",
        aliasClassName = "com.example.MainActivityAliasClassic",
        previewRes = R.drawable.smashing_ops_icon_1797762561355
    ),
    AMBER(
        id = "amber",
        label = "Amber Smash",
        subtitle = "Bold Yellow",
        aliasClassName = "com.example.MainActivityAliasAmber",
        previewRes = R.drawable.smashing_icon_amber_1797765036503
    ),
    RED(
        id = "red",
        label = "Flame Red",
        subtitle = "Spicy Street",
        aliasClassName = "com.example.MainActivityAliasRed",
        previewRes = R.drawable.smashing_icon_red_1797765034162
    ),
    VEG(
        id = "veg",
        label = "Pure Veg",
        subtitle = "Emerald Leaf",
        aliasClassName = "com.example.MainActivityAliasVeg",
        previewRes = R.drawable.smashing_icon_veg_1797765034110
    );

    companion object {
        fun fromId(id: String): AppIconOption = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

object AppIconManager {
    fun getCurrentIcon(context: Context): AppIconOption {
        val pm = context.packageManager
        for (option in AppIconOption.entries) {
            val component = ComponentName(context.packageName, option.aliasClassName)
            val state = pm.getComponentEnabledSetting(component)
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return option
            }
        }
        return AppIconOption.CLASSIC
    }

    fun switchIcon(context: Context, selected: AppIconOption) {
        val pm = context.packageManager
        for (option in AppIconOption.entries) {
            val component = ComponentName(context.packageName, option.aliasClassName)
            val desired = if (option == selected) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            if (pm.getComponentEnabledSetting(component) != desired) {
                pm.setComponentEnabledSetting(
                    component,
                    desired,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }
}
