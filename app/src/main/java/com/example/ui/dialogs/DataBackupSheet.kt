package com.example.ui.dialogs

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.tactilePress
import com.example.ui.glass.ContinuousSquircleShape
import com.example.ui.glass.GlassShapes
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataBackupSheet(
  sheetState: SheetState,
  totalTasksCount: Int,
  progressedChaptersCount: Int,
  totalQuestionsSolved: Int,
  backupStatusMessage: String?,
  isLegacyPackageDetected: Boolean = false,
  onExportBackup: (Uri) -> Unit,
  onExportToDownloads: () -> Unit = {},
  onImportBackup: (Uri) -> Unit,
  onCopyBackup: ((String) -> Unit) -> Unit = {},
  onPasteBackup: (String) -> Unit = {},
  onScanUsbBackup: () -> Unit = {},
  onDismiss: () -> Unit
) {
  val isDark = isSystemInDarkTheme()
  val bgColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
  val cardBg = if (isDark) Color(0xFF1E293B).copy(alpha = 0.75f) else Color.White
  val cardBorder = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFE2E8F0)
  val titleColor = if (isDark) DarkTextPrimary else TextPrimary
  val subColor = if (isDark) Color(0xFF94A3B8) else TextSecondary
  val clipboardManager = LocalClipboardManager.current

  // Broad MIME "*/*" avoids Samsung One UI / DocumentsUI picker failures with "application/json"
  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("*/*")
  ) { uri: Uri? ->
    if (uri != null) {
      onExportBackup(uri)
    }
  }

  val importLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    if (uri != null) {
      onImportBackup(uri)
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = bgColor,
    shape = GlassShapes.SheetTop
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 22.dp)
        .padding(bottom = 36.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(ContinuousSquircleShape(12.dp))
              .background(
                Brush.linearGradient(
                  listOf(Color(0xFF38BDF8), Color(0xFF6366F1))
                )
              ),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Filled.CloudDone,
              contentDescription = "Backup & Update Protection",
              tint = Color.White,
              modifier = Modifier.size(20.dp)
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text(
              text = "Data & Phone Update Sync",
              fontSize = 18.sp,
              fontWeight = FontWeight.Bold,
              color = titleColor
            )
            Text(
              text = "Safe migration & portable backup across updates",
              fontSize = 12.sp,
              color = subColor
            )
          }
        }

        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Close",
            tint = subColor
          )
        }
      }

      // Auto-Migration Active Badge Card
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(GlassShapes.Pill)
          .background(cardBg)
          .border(1.dp, cardBorder, GlassShapes.Pill)
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(26.dp)
              .clip(CircleShape)
              .background(Color(0xFF10B981).copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Filled.CheckCircle,
              contentDescription = null,
              tint = Color(0xFF10B981),
              modifier = Modifier.size(16.dp)
            )
          }
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = "Automatic Update Protection Active",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = titleColor
          )
        }

        Text(
          text = "When you install an updated Todoery APK over the existing app via USB, all tasks, daily notes, JEE chapters, checkpoints, and solved questions are preserved automatically via non-destructive Room migrations and atomic snapshots.",
          fontSize = 12.sp,
          lineHeight = 17.sp,
          color = subColor
        )

        // Live Stored Data Summary
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(ContinuousSquircleShape(12.dp))
            .background(if (isDark) Color(0xFF0F172A).copy(alpha = 0.65f) else Color(0xFFF1F5F9))
            .padding(horizontal = 14.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "$totalTasksCount",
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold,
              color = Color(0xFF38BDF8)
            )
            Text(text = "Tasks Saved", fontSize = 11.sp, color = subColor)
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "$progressedChaptersCount",
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold,
              color = Color(0xFF818CF8)
            )
            Text(text = "Active Chapters", fontSize = 11.sp, color = subColor)
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "$totalQuestionsSolved",
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold,
              color = Color(0xFF34D399)
            )
            Text(text = "Questions Done", fontSize = 11.sp, color = subColor)
          }
        }
      }

      // Status feedback banner
      if (!backupStatusMessage.isNullOrBlank()) {
        val isError = backupStatusMessage.contains("failed", ignoreCase = true) ||
          backupStatusMessage.contains("No backup file", ignoreCase = true)
        val bannerAccent = if (isError) Color(0xFFF59E0B) else Color(0xFF10B981)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(ContinuousSquircleShape(14.dp))
            .background(bannerAccent.copy(alpha = 0.14f))
            .border(1.dp, bannerAccent.copy(alpha = 0.35f), ContinuousSquircleShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = bannerAccent,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = backupStatusMessage,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
          )
        }
      }

      // Windows Workstation Real-Time Wi-Fi Sync Card
      val syncEngine = remember { com.example.data.sync.AuraSyncEngine.getInstance() }
      val syncState by syncEngine.connectionState.collectAsState()
      val isConnected = syncState is com.example.data.sync.SyncConnectionState.Connected

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(GlassShapes.CardSmall)
          .background(if (isDark) Color(0xFF0F172A).copy(alpha = 0.85f) else Color.White)
          .border(
            1.dp,
            if (isConnected) Color(0xFF10B981).copy(alpha = 0.5f) else Color(0xFF38BDF8).copy(alpha = 0.35f),
            GlassShapes.CardSmall
          )
          .padding(16.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Box(
              modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (isConnected) Color(0xFF10B981).copy(alpha = 0.2f) else Color(0xFF38BDF8).copy(alpha = 0.2f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Filled.CloudDone,
                contentDescription = null,
                tint = if (isConnected) Color(0xFF10B981) else Color(0xFF38BDF8),
                modifier = Modifier.size(18.dp)
              )
            }
            Column {
              Text(
                text = "WINDOWS DESKTOP WI-FI SYNC",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isConnected) Color(0xFF10B981) else Color(0xFF38BDF8),
                letterSpacing = 1.sp
              )
              Text(
                text = if (isConnected) "Connected to Windows Workstation" else "Zero-cloud local P2P sync",
                fontSize = 12.sp,
                color = subColor
              )
            }
          }

          Box(
            modifier = Modifier
              .clip(ContinuousSquircleShape(10.dp))
              .background(if (isConnected) Color(0xFF10B981) else Color(0xFF38BDF8))
              .clickable {
                if (!isConnected) {
                  syncEngine.startDiscovery()
                }
              }
              .padding(horizontal = 10.dp, vertical = 6.dp)
          ) {
            Text(
              text = if (isConnected) "Active" else "Pair / Sync",
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = Color.Black
            )
          }
        }
      }

      // Legacy package notice if the older package ID (com.aistudio.auratask.zkpqrv) is still installed
      if (isLegacyPackageDetected) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(ContinuousSquircleShape(14.dp))
            .background(Color(0xFF2563EB).copy(alpha = 0.10f))
            .border(1.dp, Color(0xFF3B82F6).copy(alpha = 0.35f), ContinuousSquircleShape(14.dp))
            .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Text(
            text = "Previous Version Detected on This Phone",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) Color(0xFF93C5FD) else Color(0xFF1D4ED8)
          )
          Text(
            text = "An older AuraTask build (different package ID) is installed separately. Export or copy its backup, then use Restore File or Paste Backup below.",
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = subColor
          )
        }
      }

      // 1-Tap Save to Downloads & Restore File Section
      Text(
        text = "USB BACKUP & PORTABLE FILE RESTORE",
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF38BDF8),
        letterSpacing = 1.sp
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        // Primary 1-Tap Save Directly to Phone Downloads (Never fails on Samsung One UI)
        Box(
          modifier = Modifier
            .weight(1f)
            .testTag("btn_export_backup")
            .clip(GlassShapes.CardSmall)
            .background(
              Brush.linearGradient(
                listOf(Color(0xFF2563EB), Color(0xFF4F46E5))
              )
            )
            .tactilePress { onExportToDownloads() }
            .padding(vertical = 14.dp, horizontal = 10.dp),
          contentAlignment = Alignment.Center
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Download,
              contentDescription = "Save to Downloads",
              tint = Color.White,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Save Backup",
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              color = Color.White
            )
          }
        }

        // Restore File Button
        Box(
          modifier = Modifier
            .weight(1f)
            .testTag("btn_import_backup")
            .clip(GlassShapes.CardSmall)
            .background(cardBg)
            .border(1.2.dp, Color(0xFF38BDF8).copy(alpha = 0.55f), GlassShapes.CardSmall)
            .tactilePress {
              runCatching {
                importLauncher.launch(arrayOf("*/*"))
              }
            }
            .padding(vertical = 14.dp, horizontal = 10.dp),
          contentAlignment = Alignment.Center
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.UploadFile,
              contentDescription = "Restore Backup File",
              tint = Color(0xFF38BDF8),
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Restore File",
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              color = titleColor
            )
          }
        }
      }

      // Secondary Row: Copy Backup / Paste Backup (Zero-file instant fallback)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Box(
          modifier = Modifier
            .weight(1f)
            .testTag("btn_copy_backup")
            .clip(ContinuousSquircleShape(14.dp))
            .background(cardBg)
            .border(1.dp, cardBorder, ContinuousSquircleShape(14.dp))
            .tactilePress {
              onCopyBackup { json ->
                clipboardManager.setText(AnnotatedString(json))
              }
            }
            .padding(vertical = 12.dp, horizontal = 10.dp),
          contentAlignment = Alignment.Center
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.ContentCopy,
              contentDescription = "Copy Backup",
              tint = subColor,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Copy Backup",
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              color = titleColor
            )
          }
        }

        Box(
          modifier = Modifier
            .weight(1f)
            .testTag("btn_paste_backup")
            .clip(ContinuousSquircleShape(14.dp))
            .background(cardBg)
            .border(1.dp, cardBorder, ContinuousSquircleShape(14.dp))
            .tactilePress {
              val clipText = clipboardManager.getText()?.text ?: ""
              onPasteBackup(clipText)
            }
            .padding(vertical = 12.dp, horizontal = 10.dp),
          contentAlignment = Alignment.Center
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.ContentPaste,
              contentDescription = "Paste Backup",
              tint = subColor,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Paste Backup",
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              color = titleColor
            )
          }
        }
      }

      // Tertiary Row: Choose Folder Export & Auto-Scan USB Backup Folder
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Box(
          modifier = Modifier
            .weight(1f)
            .testTag("btn_export_custom_folder")
            .clip(ContinuousSquircleShape(14.dp))
            .background(if (isDark) Color(0xFF1E293B).copy(alpha = 0.7f) else Color(0xFFF1F5F9))
            .border(1.dp, cardBorder, ContinuousSquircleShape(14.dp))
            .tactilePress {
              val dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy_MM_dd"))
              runCatching {
                exportLauncher.launch("Todoery_Backup_$dateStr.json")
              }.onFailure {
                onExportToDownloads()
              }
            }
            .padding(vertical = 12.dp, horizontal = 10.dp),
          contentAlignment = Alignment.Center
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.FolderOpen,
              contentDescription = "Save As File",
              tint = subColor,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Save As...",
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              color = titleColor
            )
          }
        }

        Box(
          modifier = Modifier
            .weight(1f)
            .testTag("btn_scan_usb_backup")
            .clip(ContinuousSquircleShape(14.dp))
            .background(if (isDark) Color(0xFF1E293B).copy(alpha = 0.7f) else Color(0xFFEFF6FF))
            .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.4f), ContinuousSquircleShape(14.dp))
            .tactilePress { onScanUsbBackup() }
            .padding(vertical = 12.dp, horizontal = 10.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = "Scan USB Folder",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDark) Color(0xFF7DD3FC) else Color(0xFF1D4ED8)
          )
        }
      }
    }
  }
}
