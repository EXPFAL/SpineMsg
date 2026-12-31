package com.expfal.yunayu.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.expfal.yunayu.domain.model.Account
import com.expfal.yunayu.ui.theme.YunayuTheme

/**
 * 账户选择横向锐角标签：各账户在前，「未指定」固定末位，单选互斥；
 * 账户列表为空时整行不渲染。供记一笔 / 编辑交易 / 订阅等复用。
 */
@Composable
fun AccountChipsRow(
    accounts: List<Account>,
    selectedAccountId: Long?,
    onSelect: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (accounts.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        accounts.forEach { account ->
            AccountPill(
                label = account.name,
                selected = selectedAccountId == account.id,
                onClick = { onSelect(account.id) },
            )
        }
        AccountPill(
            label = "未指定",
            selected = selectedAccountId == null,
            onClick = { onSelect(null) },
        )
    }
}

@Composable
private fun AccountPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val tokens = YunayuTheme.tokens
    Surface(
        onClick = onClick,
        shape = tokens.shapes.sharp,
        color = if (selected) tokens.colors.inkPrimary else tokens.colors.paperPure,
        border = BorderStroke(
            width = if (selected) tokens.dimens.borderStructural else tokens.dimens.borderCard,
            color = if (selected) tokens.colors.inkPrimary else tokens.colors.cardBorder,
        ),
    ) {
        Text(
            text = label,
            style = tokens.typography.metaStrong.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) tokens.colors.inkOnDark else tokens.colors.inkPrimary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}
