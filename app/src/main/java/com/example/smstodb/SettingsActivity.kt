package com.example.smstodb

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smstodb.ui.theme.SmsToDBAppTheme

/**
 * 앱 설정 액티비티.
 *
 * API 서버의 Base URL을 설정할 수 있는 화면을 제공한다.
 */
class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmsToDBAppTheme {
                SettingsScreen(onBack = { finish() })
            }
        }
    }
}

/**
 * 설정 화면 Composable.
 *
 * Base URL 입력 필드와 저장 버튼을 제공한다.
 *
 * @param onBack 뒤로가기 버튼 클릭 시 콜백
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var baseUrl by remember { mutableStateOf(SmsPreferences.getBaseUrl(context)) }
    var saved by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("설정") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로가기")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Base URL 설정
            Text(
                text = "API 서버 설정",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "엔드포인트: ${SmsPreferences.API_PATH}",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Base URL 입력 필드
            OutlinedTextField(
                value = baseUrl,
                onValueChange = {
                    baseUrl = it
                    saved = false
                },
                label = { Text("Base URL") },
                placeholder = { Text("http://host:port") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(10.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 저장 버튼
            Button(
                onClick = {
                    SmsPreferences.saveBaseUrl(context, baseUrl.trim())
                    saved = true
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("저장", fontSize = 15.sp)
            }

            // 저장 완료 메시지
            if (saved) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "저장되었습니다.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
