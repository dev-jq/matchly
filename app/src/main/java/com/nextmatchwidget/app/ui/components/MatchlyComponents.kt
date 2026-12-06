package com.nextmatchwidget.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nextmatchwidget.app.ui.theme.MatchlyColors
import com.nextmatchwidget.app.ui.theme.MatchlyRadius
import com.nextmatchwidget.app.ui.theme.MatchlySize
import com.nextmatchwidget.app.ui.theme.MatchlySpacing

// ═══════════════════════════════════════════════════════════════
// Komponenty bazowe Design Systemu Matchly (tylko aplikacja).
// Nowe i przeprojektowane ekrany korzystają wyłącznie z tych komponentów.
// ═══════════════════════════════════════════════════════════════

/** Ikona wektorowa z res/drawable (MatchlyIcons). */
@Composable
fun MatchlyIcon(
    @DrawableRes icon: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = MatchlyColors.TextSecondary,
) {
    Icon(
        painter = painterResource(icon),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(MatchlySize.icon)
    )
}

/** Okrągły kontener na ikonę (karty, listy). */
@Composable
fun MatchlyIconBadge(
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    tint: Color = MatchlyColors.Gold,
    background: Color = MatchlyColors.SurfaceHigh,
) {
    Box(
        modifier = modifier
            .size(MatchlySize.iconContainer)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        MatchlyIcon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(MatchlySize.iconSmall + 2.dp))
    }
}

/** Karta: płaska powierzchnia z subtelnym obramowaniem. */
@Composable
fun MatchlyCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    highlighted: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(MatchlySpacing.m),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(MatchlyRadius.l)
    Column(
        modifier = modifier
            .clip(shape)
            .background(MatchlyColors.Surface)
            .border(
                BorderStroke(MatchlySize.borderWidth, if (highlighted) MatchlyColors.Gold.copy(alpha = 0.6f) else MatchlyColors.Border),
                shape
            )
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun MatchlyPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = MatchlySize.buttonHeight),
        shape = RoundedCornerShape(MatchlyRadius.m),
        colors = ButtonDefaults.buttonColors(
            containerColor = MatchlyColors.Gold,
            contentColor = MatchlyColors.OnGold,
            disabledContainerColor = MatchlyColors.SurfaceHigh,
            disabledContentColor = MatchlyColors.TextTertiary,
        ),
        contentPadding = PaddingValues(horizontal = MatchlySpacing.l)
    ) {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(MatchlySize.iconSmall))
            Spacer(Modifier.width(MatchlySpacing.xs))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun MatchlySecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = MatchlySize.buttonHeight),
        shape = RoundedCornerShape(MatchlyRadius.m),
        border = BorderStroke(MatchlySize.borderWidth, MatchlyColors.BorderStrong),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MatchlyColors.Surface,
            contentColor = MatchlyColors.TextPrimary,
            disabledContentColor = MatchlyColors.TextTertiary,
        ),
        contentPadding = PaddingValues(horizontal = MatchlySpacing.l)
    ) {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(MatchlySize.iconSmall))
            Spacer(Modifier.width(MatchlySpacing.xs))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Nagłówek sekcji z opcjonalną ikoną i akcją po prawej. */
@Composable
fun MatchlySectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = MatchlySpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            MatchlyIcon(icon, contentDescription = null, tint = MatchlyColors.Gold, modifier = Modifier.size(MatchlySize.iconSmall))
            Spacer(Modifier.width(MatchlySpacing.xs))
        }
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = MatchlyColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        action?.invoke()
    }
}

/** Wiersz listy: ikona, tytuł, podtytuł, element końcowy (strzałka, przełącznik…). */
@Composable
fun MatchlyListItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    @DrawableRes icon: Int? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(MatchlyRadius.m))
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = MatchlySpacing.s, vertical = MatchlySpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when {
            leading != null -> { leading(); Spacer(Modifier.width(MatchlySpacing.s)) }
            icon != null -> { MatchlyIconBadge(icon); Spacer(Modifier.width(MatchlySpacing.s)) }
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MatchlyColors.TextPrimary,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MatchlyColors.TextSecondary,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(MatchlySpacing.xs))
            trailing()
        }
    }
}

/** Przełącznik w kolorach marki. */
@Composable
fun MatchlySwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, enabled: Boolean = true) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = MatchlyColors.OnGold,
            checkedTrackColor = MatchlyColors.Gold,
            checkedBorderColor = MatchlyColors.Gold,
            uncheckedThumbColor = MatchlyColors.TextSecondary,
            uncheckedTrackColor = MatchlyColors.SurfaceHigh,
            uncheckedBorderColor = MatchlyColors.BorderStrong,
        )
    )
}

/** Pole formularza z etykietą nad polem. */
@Composable
fun MatchlyTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    required: Boolean = false,
    error: String? = null,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            if (required) "$label *" else label,
            style = MaterialTheme.typography.labelMedium,
            color = MatchlyColors.TextSecondary,
            modifier = Modifier.padding(bottom = MatchlySpacing.xxs + 2.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = placeholder?.let { { Text(it, color = MatchlyColors.TextTertiary) } },
            singleLine = singleLine,
            isError = error != null,
            keyboardOptions = keyboardOptions,
            textStyle = MaterialTheme.typography.bodyLarge,
            shape = RoundedCornerShape(MatchlyRadius.m),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = MatchlyColors.TextPrimary,
                unfocusedTextColor = MatchlyColors.TextPrimary,
                focusedContainerColor = MatchlyColors.SurfaceHigh,
                unfocusedContainerColor = MatchlyColors.SurfaceHigh,
                focusedBorderColor = MatchlyColors.Gold,
                unfocusedBorderColor = MatchlyColors.Border,
                cursorColor = MatchlyColors.Gold,
                errorBorderColor = MatchlyColors.Error,
                errorContainerColor = MatchlyColors.SurfaceHigh,
            )
        )
        if (error != null) {
            Text(error, style = MaterialTheme.typography.bodySmall, color = MatchlyColors.Error,
                modifier = Modifier.padding(top = MatchlySpacing.xxs))
        }
    }
}

/** Dyskretne oznaczenie Premium. */
@Composable
fun MatchlyPremiumBadge(text: String = "Premium", modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(MatchlyRadius.s))
            .background(MatchlyColors.GoldSoft)
            .border(BorderStroke(MatchlySize.borderWidth, MatchlyColors.Gold.copy(alpha = 0.35f)), RoundedCornerShape(MatchlyRadius.s))
            .padding(horizontal = MatchlySpacing.xs, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(com.nextmatchwidget.app.ui.theme.MatchlyIcons.Premium), contentDescription = null,
            tint = MatchlyColors.Gold, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(MatchlySpacing.xxs))
        Text(text, style = MaterialTheme.typography.labelSmall, color = MatchlyColors.Gold)
    }
}

/** Pusty stan: ikona, tytuł, opis, opcjonalna akcja. */
@Composable
fun MatchlyEmptyState(
    @DrawableRes icon: Int,
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(MatchlySpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MatchlySpacing.s)
    ) {
        MatchlyIcon(icon, contentDescription = null, tint = MatchlyColors.Gold, modifier = Modifier.size(48.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = MatchlyColors.TextPrimary, textAlign = TextAlign.Center)
        if (message != null) {
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MatchlyColors.TextSecondary, textAlign = TextAlign.Center)
        }
        if (actionText != null && onAction != null) {
            Spacer(Modifier.height(MatchlySpacing.xs))
            MatchlyPrimaryButton(actionText, onAction, icon = com.nextmatchwidget.app.ui.theme.MatchlyIcons.Add)
        }
    }
}

/** Stan ładowania. */
@Composable
fun MatchlyLoadingState(modifier: Modifier = Modifier, message: String? = null) {
    Column(
        modifier = modifier.fillMaxWidth().padding(MatchlySpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MatchlySpacing.s)
    ) {
        CircularProgressIndicator(color = MatchlyColors.Gold, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
        if (message != null) {
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MatchlyColors.TextSecondary)
        }
    }
}

/** Komunikat błędu z opcją ponowienia. */
@Composable
fun MatchlyErrorState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    retryText: String? = null,
    onRetry: (() -> Unit)? = null,
) {
    MatchlyCard(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            MatchlyIcon(com.nextmatchwidget.app.ui.theme.MatchlyIcons.Error, contentDescription = null, tint = MatchlyColors.Error)
            Spacer(Modifier.width(MatchlySpacing.s))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MatchlyColors.TextPrimary)
                if (message != null) {
                    Text(message, style = MaterialTheme.typography.bodySmall, color = MatchlyColors.TextSecondary)
                }
            }
        }
        if (retryText != null && onRetry != null) {
            Spacer(Modifier.height(MatchlySpacing.s))
            MatchlySecondaryButton(retryText, onRetry, icon = com.nextmatchwidget.app.ui.theme.MatchlyIcons.Refresh,
                modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Pole wyszukiwania z ikoną lupy i przyciskiem czyszczenia. */
@Composable
fun MatchlySearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    clearDescription: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, color = MatchlyColors.TextTertiary, style = MaterialTheme.typography.bodyMedium) },
        leadingIcon = { MatchlyIcon(com.nextmatchwidget.app.ui.theme.MatchlyIcons.Search, contentDescription = null) },
        trailingIcon = if (value.isNotEmpty()) {
            {
                androidx.compose.material3.IconButton(onClick = { onValueChange("") }) {
                    MatchlyIcon(com.nextmatchwidget.app.ui.theme.MatchlyIcons.Close, contentDescription = clearDescription)
                }
            }
        } else null,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge,
        shape = RoundedCornerShape(MatchlyRadius.m),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = MatchlyColors.TextPrimary,
            unfocusedTextColor = MatchlyColors.TextPrimary,
            focusedContainerColor = MatchlyColors.Surface,
            unfocusedContainerColor = MatchlyColors.Surface,
            focusedBorderColor = MatchlyColors.Gold,
            unfocusedBorderColor = MatchlyColors.Border,
            cursorColor = MatchlyColors.Gold,
        )
    )
}

/**
 * Okno dialogowe w stylu Matchly: opcjonalna ikona, tytuł, opis, treść i przyciski.
 * Przyciski układane w wierszu: [dismissText] (drugorzędny) + [confirmText] (główny).
 */
@Composable
fun MatchlyDialog(
    title: String,
    onDismissRequest: () -> Unit,
    @DrawableRes icon: Int? = null,
    message: String? = null,
    confirmText: String? = null,
    onConfirm: (() -> Unit)? = null,
    dismissText: String? = null,
    onDismiss: (() -> Unit)? = null,
    destructive: Boolean = false,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismissRequest) {
        MatchlyCard(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(androidx.compose.foundation.rememberScrollState()),
            contentPadding = PaddingValues(MatchlySpacing.xl)
        ) {
            if (icon != null) {
                MatchlyIcon(icon, contentDescription = null,
                    tint = if (destructive) MatchlyColors.Error else MatchlyColors.Gold,
                    modifier = Modifier.size(32.dp).align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(MatchlySpacing.s))
            }
            Text(title, style = MaterialTheme.typography.titleLarge, color = MatchlyColors.TextPrimary,
                textAlign = if (icon != null) TextAlign.Center else TextAlign.Start,
                modifier = Modifier.fillMaxWidth())
            if (message != null) {
                Spacer(Modifier.height(MatchlySpacing.xs))
                Text(message, style = MaterialTheme.typography.bodyMedium, color = MatchlyColors.TextSecondary,
                    textAlign = if (icon != null) TextAlign.Center else TextAlign.Start,
                    modifier = Modifier.fillMaxWidth())
            }
            if (content != null) {
                Spacer(Modifier.height(MatchlySpacing.l))
                content()
            }
            if (confirmText != null || dismissText != null) {
                Spacer(Modifier.height(MatchlySpacing.xl))
                Row(horizontalArrangement = Arrangement.spacedBy(MatchlySpacing.s)) {
                    if (dismissText != null) {
                        MatchlySecondaryButton(dismissText, onDismiss ?: onDismissRequest, modifier = Modifier.weight(1f))
                    }
                    if (confirmText != null && onConfirm != null) {
                        if (destructive) {
                            Button(
                                onClick = onConfirm,
                                modifier = Modifier.weight(1f).heightIn(min = MatchlySize.buttonHeight),
                                shape = RoundedCornerShape(MatchlyRadius.m),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MatchlyColors.Error,
                                    contentColor = MatchlyColors.TextPrimary
                                )
                            ) { Text(confirmText, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
                        } else {
                            MatchlyPrimaryButton(confirmText, onConfirm, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/** Pole wyboru (data, godzina…) — wygląda jak pole formularza, otwiera wybór po dotknięciu. */
@Composable
fun MatchlyPickerField(
    label: String,
    value: String?,
    placeholder: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    required: Boolean = false,
    valueHighlighted: Boolean = false,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            if (required) "$label *" else label,
            style = MaterialTheme.typography.labelMedium,
            color = MatchlyColors.TextSecondary,
            modifier = Modifier.padding(bottom = MatchlySpacing.xxs + 2.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(MatchlyRadius.m))
                .background(MatchlyColors.SurfaceHigh)
                .border(BorderStroke(MatchlySize.borderWidth, MatchlyColors.Border), RoundedCornerShape(MatchlyRadius.m))
                .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
                .padding(horizontal = MatchlySpacing.m),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MatchlyIcon(icon, contentDescription = null, modifier = Modifier.size(MatchlySize.iconSmall + 2.dp))
            Spacer(Modifier.width(MatchlySpacing.s))
            Text(
                value ?: placeholder,
                style = if (valueHighlighted && value != null) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                color = when {
                    value == null -> MatchlyColors.TextTertiary
                    valueHighlighted -> MatchlyColors.Gold
                    else -> MatchlyColors.TextPrimary
                },
                modifier = Modifier.weight(1f)
            )
            MatchlyIcon(com.nextmatchwidget.app.ui.theme.MatchlyIcons.ChevronRight, contentDescription = null,
                tint = MatchlyColors.TextTertiary, modifier = Modifier.size(MatchlySize.iconSmall))
        }
    }
}

/** Przełącznik segmentowy (np. Dom / Wyjazd). */
@Composable
fun MatchlySegmentedControl(
    options: List<Pair<Int, String>>,   // ikona + etykieta
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MatchlyRadius.m))
            .background(MatchlyColors.SurfaceHigh)
            .border(BorderStroke(MatchlySize.borderWidth, MatchlyColors.Border), RoundedCornerShape(MatchlyRadius.m))
            .padding(MatchlySpacing.xxs),
        horizontalArrangement = Arrangement.spacedBy(MatchlySpacing.xxs)
    ) {
        options.forEachIndexed { index, (icon, label) ->
            val selected = index == selectedIndex
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(MatchlyRadius.s))
                    .background(if (selected) MatchlyColors.Gold else Color.Transparent)
                    .clickable(role = Role.RadioButton, onClick = { onSelect(index) }),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(painterResource(icon), contentDescription = null,
                    tint = if (selected) MatchlyColors.OnGold else MatchlyColors.TextSecondary,
                    modifier = Modifier.size(MatchlySize.iconSmall))
                Spacer(Modifier.width(MatchlySpacing.xs))
                Text(label, style = MaterialTheme.typography.labelLarge,
                    color = if (selected) MatchlyColors.OnGold else MatchlyColors.TextSecondary)
            }
        }
    }
}
