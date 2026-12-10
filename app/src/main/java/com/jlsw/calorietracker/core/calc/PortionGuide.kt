package com.jlsw.calorietracker.core.calc

import kotlin.math.roundToInt

data class PortionUnit(
    val label: String,
    val grams: Double,
    val hint: String = ""
)

data class VisualPortionRef(
    val icon: String,
    val title: String,
    val detail: String,
    val weightRange: String
)

object PortionGuide {

    val VISUAL_REFERENCES: List<VisualPortionRef> = listOf(
        VisualPortionRef(
            icon = "🍚",
            title = "家用小饭碗（直径约 11cm）",
            detail = "平平盛满一碗熟米饭约 150g，冒尖满碗约 200g；外卖盒饭/拉面大碗约 250~300g",
            weightRange = "150 ~ 250 g"
        ),
        VisualPortionRef(
            icon = "✊",
            title = "1 个拳头大小",
            detail = "约等于 1 份主食（米饭/红薯/馒头）、1 个中等苹果或 1 份炒熟的蔬菜",
            weightRange = "120 ~ 150 g"
        ),
        VisualPortionRef(
            icon = "🖐️",
            title = "1 个掌心大小（不含手指、约一指厚）",
            detail = "鸡胸肉、瘦牛肉、鱼片、猪里脊等高蛋白肉类的理想单餐参考份量",
            weightRange = "80 ~ 100 g"
        ),
        VisualPortionRef(
            icon = "🍽️",
            title = "餐盘炒菜（家用 8 寸圆盘）",
            detail = "单人外食/家常菜的半盘约 150g，一整盘约 300g（中餐炒菜通常含 6~12g 烹调油）",
            weightRange = "150 / 300 g"
        ),
        VisualPortionRef(
            icon = "👍",
            title = "1 个大拇指（指节）",
            detail = "坚果、花生酱、奶酪、黄油等高热量密度食材的参考量",
            weightRange = "10 ~ 15 g"
        ),
        VisualPortionRef(
            icon = "🥄",
            title = "1 平瓷勺（家用汤匙）",
            detail = "烹调油 1 瓷勺 ≈ 10g (90 kcal)；白糖/蚝油/沙拉酱 1 瓷勺 ≈ 15g",
            weightRange = "10 ~ 15 g"
        ),
        VisualPortionRef(
            icon = "🥤",
            title = "杯装饮品参照",
            detail = "普通盒装牛奶 250ml；咖啡中杯约 350ml；常规中杯奶茶 500ml、大杯 700ml",
            weightRange = "250 ~ 700 ml"
        )
    )

    fun unitsForFood(
        category: String,
        foodName: String,
        defaultUnitLabel: String,
        defaultUnitGrams: Int,
        customBowlGrams: Int = 180
    ): List<PortionUnit> {
        val safeBowl = customBowlGrams.coerceIn(80, 450).toDouble()
        val list = mutableListOf<PortionUnit>()

        val isRice = listOf("米饭", "糙米饭", "杂粮饭", "炒饭").any { foodName.contains(it) }
        val isSoupOrNoodle = listOf("粥", "面", "粉", "馄饨", "汤", "麻辣烫").any { foodName.contains(it) }
        val isDrink = listOf("奶", "豆浆", "咖啡", "茶", "可乐", "汁", "水", "饮").any { foodName.contains(it) }

        when {
            isRice -> {
                list += PortionUnit("小碗", (safeBowl * 0.78).roundToInt().toDouble(), "平平小半碗")
                list += PortionUnit("标准碗", safeBowl, "按您的饭碗设置")
                list += PortionUnit("大碗", (safeBowl * 1.38).roundToInt().toDouble(), "外卖盒/大碗")
            }
            isSoupOrNoodle -> {
                list += PortionUnit("小碗", 200.0, "家用小碗")
                list += PortionUnit("标准碗", 320.0, "常规面/粥碗")
                list += PortionUnit("大碗", 450.0, "面馆大碗")
            }
            isDrink -> {
                list += PortionUnit("小杯/盒", 250.0, "250ml")
                list += PortionUnit("中杯", 350.0, "350ml")
                list += PortionUnit("大杯/瓶", 500.0, "500ml")
            }
            else -> {
                if (defaultUnitLabel.isNotBlank() && defaultUnitGrams > 0 && defaultUnitLabel != "克") {
                    list += PortionUnit(defaultUnitLabel, defaultUnitGrams.toDouble(), "推荐常用单位")
                }
                when (category) {
                    "常见中餐", "蔬菜菌藻" -> {
                        if (list.none { it.label == "一拳" }) list += PortionUnit("一拳", 120.0, "约1拳大小")
                        if (list.none { it.label == "半盘" }) list += PortionUnit("半盘", 150.0, "约半盘")
                        if (list.none { it.label == "一盘" }) list += PortionUnit("一盘", 300.0, "整盘菜")
                    }
                    "肉蛋水产" -> {
                        if (list.none { it.label == "一掌心" }) list += PortionUnit("一掌心", 90.0, "不含手指")
                    }
                    "水果" -> {
                        if (list.none { it.label == "一拳" }) list += PortionUnit("一拳", 150.0, "中等大小")
                    }
                    "主食谷物" -> {
                        if (list.none { it.label == "标准碗" }) list += PortionUnit("标准碗", safeBowl, "按饭碗估算")
                    }
                    "豆奶坚果" -> {
                        if (list.none { it.label == "一小把" }) list += PortionUnit("一小把", 25.0, "约25g")
                    }
                }
            }
        }

        // Always provide exact gram entry
        list += PortionUnit("克", 1.0, "精确克数")
        return list.distinctBy { it.label }
    }
}
