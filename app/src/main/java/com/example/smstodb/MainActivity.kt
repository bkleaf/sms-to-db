package com.example.smstodb

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.compose.ui.tooling.preview.Preview
import com.example.smstodb.ui.theme.SmsToDBAppTheme

/**
 * 앱의 메인 액티비티.
 *
 * Jetpack Compose UI를 설정하고 SMS 수신에 필요한 런타임 권한을 요청한다.
 */
class MainActivity : ComponentActivity() {
    /**
     * 액티비티 생성 시 호출된다.
     *
     * Compose UI를 설정하고, SMS 수신 권한(RECEIVE_SMS, READ_SMS)이 없으면 권한을 요청한다.
     *
     * @param savedInstanceState 이전 상태 번들
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmsToDBAppTheme {
                MainScreen()
            }
        }

        val permissions = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS)
            != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.RECEIVE_SMS)
            permissions.add(Manifest.permission.READ_SMS)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (permissions.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, permissions.toTypedArray(), 1)
        }
    }
}

/**
 * 메인 화면 레이아웃. TopAppBar에 설정 버튼을 포함한다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    val context = LocalContext.current
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("SMS → DB 전송") },
                actions = {
                    // 우 상단 설정 버튼
                    IconButton(onClick = {
                        context.startActivity(Intent(context, SettingsActivity::class.java))
                    }) {
                        Icon(Icons.Default.Settings, contentDescription = "설정")
                    }
                }
            )
        }
    ) { innerPadding ->
        SmsToDbScreen(modifier = Modifier.padding(innerPadding))
    }
}

/**
 * SMS → DB 전송 앱의 메인 화면 Composable.
 *
 * 전화번호 및 코멘트 입력, 등록된 전화번호 목록 표시, 삭제 기능을 제공한다.
 *
 * @param modifier 외부에서 전달받는 Modifier
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmsToDbScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var phoneInput by remember { mutableStateOf("") }
    var commentInput by remember { mutableStateOf("") }
    var phoneEntries by remember { mutableStateOf(SmsPreferences.getPhoneEntries(context)) }
    var isServiceRunning by remember { mutableStateOf(SmsService.isRunning) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        // 서비스 상태 카드
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isServiceRunning)
                    MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isServiceRunning) "SMS 감시 중" else "SMS 감시 중지",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
                        color = if (isServiceRunning)
                            MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isServiceRunning) "백그라운드에서 실행 중" else "서비스가 중지되었습니다",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = if (isServiceRunning)
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
                Button(
                    onClick = {
                        val serviceIntent = Intent(context, SmsService::class.java)
                        if (isServiceRunning) {
                            context.stopService(serviceIntent)
                        } else {
                            ContextCompat.startForegroundService(context, serviceIntent)
                        }
                        isServiceRunning = !isServiceRunning
                    },
                    modifier = Modifier.height(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = if (isServiceRunning)
                        ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    else ButtonDefaults.buttonColors()
                ) {
                    Text(
                        text = if (isServiceRunning) "중지" else "시작",
                        fontSize = 15.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 전화번호 입력 영역
        OutlinedTextField(
            value = phoneInput,
            onValueChange = { phoneInput = it },
            label = { Text("전화번호") },
            placeholder = { Text("010-1234-5678") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(10.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = commentInput,
                onValueChange = { commentInput = it },
                label = { Text("코멘트") },
                placeholder = { Text("홍길동") },
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = RoundedCornerShape(10.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Button(
                onClick = {
                    if (phoneInput.isNotBlank()) {
                        SmsPreferences.addPhoneNumber(context, phoneInput.trim(), commentInput.trim())
                        phoneEntries = SmsPreferences.getPhoneEntries(context)
                        phoneInput = ""
                        commentInput = ""
                    }
                },
                modifier = Modifier.height(52.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("추가", fontSize = 15.sp)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 등록된 전화번호 목록
        Text(
            text = "등록된 전화번호 (${phoneEntries.size}개)",
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (phoneEntries.isEmpty()) {
            Text(
                text = "등록된 번호가 없습니다.",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                items(phoneEntries) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.number,
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp)
                            )
                            if (entry.comment.isNotBlank()) {
                                Text(
                                    text = entry.comment,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(
                            onClick = {
                                SmsPreferences.removePhoneNumber(context, entry.number)
                                phoneEntries = SmsPreferences.getPhoneEntries(context)
                            }
                        ) {
                            Text("삭제", fontSize = 14.sp)
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

/**
 * [SmsToDbScreen]의 미리보기 Composable.
 *
 * Android Studio에서 UI를 미리 확인할 수 있다.
 */
@Preview(
    showBackground = true,
    showSystemUi = true,
    name = "Galaxy S22+",
    device = "spec:width=393dp,height=851dp,dpi=393"
)
@Composable
fun SmsToDbScreenPreview() {
    SmsToDBAppTheme {
        MainScreen()
    }
}
