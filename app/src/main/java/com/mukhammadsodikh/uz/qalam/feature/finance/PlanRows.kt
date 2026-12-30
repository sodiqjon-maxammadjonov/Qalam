package com.mukhammadsodikh.uz.qalam.feature.finance

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.core.design.Art
import com.mukhammadsodikh.uz.qalam.core.design.blue
import com.mukhammadsodikh.uz.qalam.core.design.ink
import com.mukhammadsodikh.uz.qalam.core.design.leaf
import com.mukhammadsodikh.uz.qalam.core.design.orange
import com.mukhammadsodikh.uz.qalam.domain.model.Budget
import com.mukhammadsodikh.uz.qalam.domain.model.Goal
import com.mukhammadsodikh.uz.qalam.domain.model.budgetUsage
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.domain.model.ratio
import com.mukhammadsodikh.uz.qalam.domain.model.zero
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.components.Big
import com.mukhammadsodikh.uz.qalam.presentation.components.Cell
import com.mukhammadsodikh.uz.qalam.presentation.components.Meter
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx

@Composable
fun Ui.BudgetRow(v: Budget) {
    val (spent, miss) = remember(d, v, today) { d.budgetUsage(v, today) }
    val left = v.limit.num() - spent
    Panel(click = { go("budget", v.id) }) {
        Cell(
            "chartpie",
            t(v.period) + " · " + if (v.category.isBlank()) t("all") else cat(v.category),
            t(if (left < zero) "over" else "left") + " " + fmt(left.abs(), v.currency),
            if (left < zero) orange else blue,
        )
        Meter(ratio(spent, v.limit.num()), if (left < zero) warm else link)
        Tx(fmt(spent, v.currency) + " / " + fmt(v.limit.num(), v.currency), 14, true)
        if (miss) Tx(t("missing"), 12, c = warm)
    }
}

@Composable
fun Ui.GoalRow(g: Goal) {
    Panel(pad = 0, gap = 0, click = { go("goal", g.id) }) {
        Box(Modifier.fillMaxWidth().heightIn(min = 112.dp)) {
            Art(5, Modifier.matchParentSize())
            Column(
                Modifier.fillMaxWidth(.65f).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Tx(g.name, 19, true, ink, lines = 2)
                Big(fmt(g.saved.num(), g.currency), 22, ink)
            }
        }
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Meter(ratio(g.saved.num(), g.amount.num()), leaf)
            Tx(
                if (g.saved.num() >= g.amount.num()) t("goalReached")
                else t("target") + " · " + fmt(g.amount.num(), g.currency),
                14,
                true,
            )
            if (g.date > 0) Tx(date(g.date), 13, c = sub)
        }
    }
}
