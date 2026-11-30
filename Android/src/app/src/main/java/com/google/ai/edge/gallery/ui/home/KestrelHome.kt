/*
 * Copyright 2026 Kestrel AI contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.ai.edge.gallery.ui.home

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.ai.edge.gallery.R
import com.google.ai.edge.gallery.data.Accelerator
import com.google.ai.edge.gallery.data.BuiltInTaskId
import com.google.ai.edge.gallery.data.Model
import com.google.ai.edge.gallery.data.ModelDownloadStatusType
import com.google.ai.edge.gallery.data.Task
import com.google.ai.edge.gallery.ui.modelmanager.ModelManagerViewModel
import com.google.ai.edge.gallery.ui.theme.headingFontFamily
import java.util.Locale

/** One home-screen row: a task, the icon to show and its one-line description. */
private data class ToolEntry(val taskId: String, val icon: ImageVector, @StringRes val desc: Int)

private val CREATE =
  listOf(
    ToolEntry(BuiltInTaskId.LLM_CHAT, Icons.AutoMirrored.Outlined.Chat, R.string.kestrel_desc_chat),
    ToolEntry(BuiltInTaskId.LLM_ASK_IMAGE, Icons.Outlined.Visibility, R.string.kestrel_desc_vision),
    ToolEntry(BuiltInTaskId.LLM_ASK_AUDIO, Icons.Outlined.Mic, R.string.kestrel_desc_transcribe),
    ToolEntry(BuiltInTaskId.LLM_PROMPT_LAB, Icons.Outlined.EditNote, R.string.kestrel_desc_prompt_builder),
  )

private val AUTOMATE =
  listOf(
    ToolEntry(BuiltInTaskId.LLM_AGENT_CHAT, Icons.Outlined.AutoAwesome, R.string.kestrel_desc_skills),
    ToolEntry(
      BuiltInTaskId.LLM_MOBILE_ACTIONS,
      Icons.Outlined.PhoneAndroid,
      R.string.kestrel_desc_phone_actions,
    ),
  )

private val MEDIA =
  listOf(
    ToolEntry(BuiltInTaskId.SMART_ALBUM, Icons.Outlined.ImageSearch, R.string.kestrel_desc_photo_search),
    ToolEntry(
      BuiltInTaskId.VIDEO_MOMENT_FINDER,
      Icons.Outlined.VideoLibrary,
      R.string.kestrel_desc_video_search,
    ),
  )

/** Kestrel's line icon for a task, shared by the home list and [TaskIcon]; null if none. */
fun kestrelTaskIcon(taskId: String): ImageVector? =
  (CREATE + AUTOMATE + MEDIA).firstOrNull { it.taskId == taskId }?.icon

/** Task ids that never appear on the home screen (internal or test tasks). */
private val HIDDEN_TASK_IDS = setOf(BuiltInTaskId.LLM_TEST)

private val CARD_SHAPE = RoundedCornerShape(20.dp)

/**
 * Kestrel AI home: a status card for the recommended model on this phone, then the tools grouped
 * into lists. Replaces upstream's title, promo and tile grid.
 */
@Composable
fun KestrelHome(
  modelManagerViewModel: ModelManagerViewModel,
  tasks: List<Task>,
  modelDownloadStatusTypes: Map<String, ModelDownloadStatusType>,
  topPadding: androidx.compose.ui.unit.Dp,
  bottomPadding: androidx.compose.ui.unit.Dp,
  navigateToTaskScreen: (Task) -> Unit,
  onModelsClicked: () -> Unit,
  onSettingsClicked: () -> Unit,
) {
  val byId = remember(tasks) { tasks.associateBy { it.id } }
  val known = (CREATE + AUTOMATE + MEDIA).map { it.taskId }.toSet()
  val others =
    remember(tasks) { tasks.filter { it.id !in known && it.id !in HIDDEN_TASK_IDS } }
  val chatTask = byId[BuiltInTaskId.LLM_CHAT]

  Column(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .verticalScroll(rememberScrollState())
        .padding(top = topPadding, bottom = bottomPadding + 16.dp)
  ) {
    KestrelHeader(onModelsClicked = onModelsClicked, onSettingsClicked = onSettingsClicked)

    if (chatTask != null) {
      StatusCard(
        modelManagerViewModel = modelManagerViewModel,
        chatTask = chatTask,
        modelDownloadStatusTypes = modelDownloadStatusTypes,
        onStartChat = { navigateToTaskScreen(chatTask) },
        onModelsClicked = onModelsClicked,
      )
    }

    ToolSection(R.string.kestrel_section_create, CREATE, byId, navigateToTaskScreen)
    ToolSection(R.string.kestrel_section_automate, AUTOMATE, byId, navigateToTaskScreen)
    ToolSection(R.string.kestrel_section_media, MEDIA, byId, navigateToTaskScreen)
    if (others.isNotEmpty()) {
      SectionTitle(R.string.kestrel_section_more)
      ToolList(
        rows = others.map { it to (Icons.Outlined.Extension to it.shortDescription) },
        onClick = navigateToTaskScreen,
      )
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 20.dp).padding(top = 28.dp),
    ) {
      Icon(
        Icons.Outlined.Lock,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(16.dp),
      )
      Spacer(Modifier.size(10.dp))
      Text(
        stringResource(R.string.kestrel_privacy_footer),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun KestrelHeader(onModelsClicked: () -> Unit, onSettingsClicked: () -> Unit) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
  ) {
    Image(
      painter = painterResource(R.drawable.kestrel_logo),
      contentDescription = null,
      modifier = Modifier.size(40.dp).clip(CircleShape),
    )
    Spacer(Modifier.size(10.dp))
    Text(
      stringResource(R.string.kestrel_wordmark),
      fontFamily = headingFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 21.sp,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.weight(1f),
    )
    IconButton(onClick = onModelsClicked) {
      Icon(
        Icons.AutoMirrored.Outlined.ListAlt,
        contentDescription = stringResource(R.string.kestrel_home_models),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    IconButton(onClick = onSettingsClicked) {
      Icon(
        Icons.Outlined.Settings,
        contentDescription = stringResource(R.string.kestrel_home_settings),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

/** True on phones whose SoC is a Google Tensor chip with a TPU that runs our models (G5+). */
private fun hasSupportedTpu(): Boolean {
  val soc = Build.SOC_MODEL.lowercase(Locale.ROOT)
  val gen = Regex("""tensor\s+g?(\d+)""").find(soc)?.groupValues?.get(1)?.toIntOrNull() ?: 0
  return gen >= 5
}

private fun isTpuModel(model: Model): Boolean =
  model.currentAccelerator.let { it == Accelerator.NPU || it == Accelerator.TPU }

@Composable
private fun StatusCard(
  modelManagerViewModel: ModelManagerViewModel,
  chatTask: Task,
  modelDownloadStatusTypes: Map<String, ModelDownloadStatusType>,
  onStartChat: () -> Unit,
  onModelsClicked: () -> Unit,
) {
  val model = chatTask.models.firstOrNull()
  val tpu = hasSupportedTpu()
  val onTpu = model != null && isTpuModel(model)
  val downloaded =
    model != null && modelDownloadStatusTypes[model.name] == ModelDownloadStatusType.SUCCEEDED
  // Most recent benchmark of this model on this phone, if any.
  val bench =
    remember(model?.name) {
      model?.let { m ->
        runCatching {
            modelManagerViewModel.dataStoreRepository
              .getAllBenchmarkResults()
              .mapNotNull { r -> r.llmResult.takeIf { r.hasLlmResult() } }
              .filter { it.baiscInfo.modelName == m.name }
              .maxByOrNull { it.baiscInfo.endMs }
          }
          .getOrNull()
      }
    }
  val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

  Column(
    verticalArrangement = Arrangement.spacedBy(16.dp),
    modifier =
      Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        .fillMaxWidth()
        .clip(CARD_SHAPE)
        .background(MaterialTheme.colorScheme.surfaceContainerLow)
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CARD_SHAPE)
        .padding(20.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        listOf(Build.MODEL, Build.SOC_MODEL).filter { it.isNotBlank() }.joinToString(" · "),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.weight(1f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      TpuBadge(
        text = stringResource(if (tpu) R.string.kestrel_home_tpu_ready else R.string.kestrel_home_no_tpu),
        highlighted = tpu,
      )
    }

    if (model != null) {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          model.displayName.ifEmpty { model.name },
          fontFamily = headingFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 24.sp,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          stringResource(
            when {
              !downloaded -> R.string.kestrel_home_not_downloaded
              onTpu -> R.string.kestrel_home_runs_on_tpu
              else -> R.string.kestrel_home_runs_on_gpu
            }
          ),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (bench != null) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatTile(formatSpeed(bench.stats.prefillSpeed.avg), R.string.kestrel_home_stat_read, Modifier.weight(1f))
        StatTile(formatSpeed(bench.stats.decodeSpeed.avg), R.string.kestrel_home_stat_write, Modifier.weight(1f))
        StatTile(
          String.format(Locale.getDefault(), "%.1f s", bench.stats.firstInitTimeMs / 1000.0),
          R.string.kestrel_home_stat_load,
          Modifier.weight(1f),
        )
      }
    } else if (model != null && downloaded) {
      Text(
        stringResource(R.string.kestrel_home_benchmark_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Button(
        onClick = onStartChat,
        shape = RoundedCornerShape(14.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor =
              if (isDark) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.primary,
            contentColor =
              if (isDark) MaterialTheme.colorScheme.onPrimaryContainer
              else MaterialTheme.colorScheme.onPrimary,
          ),
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
      ) {
        Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(8.dp))
        Text(stringResource(R.string.kestrel_home_start_chat), fontWeight = FontWeight.SemiBold)
      }
      OutlinedButton(
        onClick = onModelsClicked,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.heightIn(min = 48.dp),
      ) {
        Text(stringResource(R.string.kestrel_home_models), color = MaterialTheme.colorScheme.onSurface)
      }
    }
  }
}

private fun formatSpeed(v: Double): String =
  if (v >= 100) String.format(Locale.getDefault(), "%,.0f", v)
  else String.format(Locale.getDefault(), "%.1f", v)

@Composable
private fun StatTile(value: String, @StringRes label: Int, modifier: Modifier) {
  Column(
    verticalArrangement = Arrangement.spacedBy(2.dp),
    modifier =
      modifier
        .clip(RoundedCornerShape(12.dp))
        .background(MaterialTheme.colorScheme.background)
        .padding(horizontal = 12.dp, vertical = 10.dp),
  ) {
    Text(
      value,
      fontFamily = headingFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 18.sp,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
    )
    Text(
      stringResource(label),
      fontSize = 11.sp,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
    )
  }
}

/** Gold "TPU" pill. Gold is reserved for the TPU across the app. */
@Composable
fun TpuBadge(text: String, highlighted: Boolean = true, modifier: Modifier = Modifier) {
  val bg = if (highlighted) MaterialTheme.colorScheme.tertiary else Color.Transparent
  val fg =
    if (highlighted) MaterialTheme.colorScheme.onTertiary
    else MaterialTheme.colorScheme.onSurfaceVariant
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier =
      modifier
        .clip(RoundedCornerShape(50))
        .background(bg)
        .then(
          if (highlighted) Modifier
          else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(50))
        )
        .padding(horizontal = 10.dp, vertical = 4.dp),
  ) {
    if (highlighted) {
      Icon(Icons.Rounded.Bolt, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
      Spacer(Modifier.size(4.dp))
    }
    Text(text, color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
private fun SectionTitle(@StringRes title: Int) {
  Text(
    stringResource(title).uppercase(Locale.getDefault()),
    fontFamily = headingFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 13.sp,
    letterSpacing = 1.2.sp,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 8.dp),
  )
}

@Composable
private fun ToolSection(
  @StringRes title: Int,
  entries: List<ToolEntry>,
  byId: Map<String, Task>,
  onClick: (Task) -> Unit,
) {
  val rows =
    entries.mapNotNull { e ->
      byId[e.taskId]?.let { t -> t to (e.icon to stringResource(e.desc)) }
    }
  if (rows.isEmpty()) return
  SectionTitle(title)
  ToolList(rows = rows, onClick = onClick)
}

@Composable
private fun ToolList(rows: List<Pair<Task, Pair<ImageVector, String>>>, onClick: (Task) -> Unit) {
  Column(
    modifier =
      Modifier.padding(horizontal = 20.dp)
        .fillMaxWidth()
        .clip(CARD_SHAPE)
        .background(MaterialTheme.colorScheme.surfaceContainerLow)
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CARD_SHAPE)
  ) {
    rows.forEachIndexed { index, (task, iconAndDesc) ->
      if (index > 0) {
        Box(
          Modifier.fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        )
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
          Modifier.fillMaxWidth()
            .clickable(role = Role.Button, onClick = { onClick(task) })
            .padding(horizontal = 16.dp, vertical = 14.dp),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.size(40.dp)
              .clip(RoundedCornerShape(12.dp))
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
        ) {
          Icon(
            iconAndDesc.first,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
        }
        Spacer(Modifier.size(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            task.label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurface,
          )
          if (iconAndDesc.second.isNotBlank()) {
            Text(
              iconAndDesc.second,
              style = MaterialTheme.typography.bodySmall,
              fontSize = 13.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Icon(
          Icons.AutoMirrored.Rounded.KeyboardArrowRight,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.outline,
        )
      }
    }
  }
}
