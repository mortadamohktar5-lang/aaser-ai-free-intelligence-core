package com.aaserai.core.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aaserai.core.data.*
import com.aaserai.core.security.KeyVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(vault: KeyVault) {
    val context = LocalContext.current
    val dao = remember { AaserDatabase.get(context).messages() }
    val history by dao.observe().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var prompt by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf("جاهز. أضف مفتاح مزود مجاني من الإعدادات.") }
    var orKey by remember { mutableStateOf("") }
    var groqKey by remember { mutableStateOf("") }
    var gemKey by remember { mutableStateOf("") }
    var geminiFreeTierConfirmed by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("AASER AI", style = MaterialTheme.typography.headlineMedium)
            TextButton(onClick = { settings = !settings }) { Text(if (settings) "المحادثة" else "الإعدادات") }
        }
        if (settings) {
            Text("المفاتيح تحفظ مشفرة على هذا الجهاز")
            Text("تنبيه التكلفة: لا يُسمح باستخدام Gemini إلا بعد تأكيد أن مشروع Google AI Studio مضبوط على Free Tier وأن الفوترة غير مفعلة.")
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Checkbox(checked = geminiFreeTierConfirmed, onCheckedChange = { geminiFreeTierConfirmed = it })
                Text("أؤكد أن مشروع Gemini على الخطة المجانية فقط")
            }
            OutlinedTextField(orKey, { orKey = it }, Modifier.fillMaxWidth(), label = { Text("OpenRouter key") }, visualTransformation = PasswordVisualTransformation())
            OutlinedTextField(groqKey, { groqKey = it }, Modifier.fillMaxWidth(), label = { Text("Groq key") }, visualTransformation = PasswordVisualTransformation())
            OutlinedTextField(gemKey, { gemKey = it }, Modifier.fillMaxWidth(), label = { Text("Gemini key") }, visualTransformation = PasswordVisualTransformation())
            Button(onClick = {
                if (orKey.isNotBlank()) vault.put(Provider.OPENROUTER, orKey.trim())
                if (groqKey.isNotBlank()) vault.put(Provider.GROQ, groqKey.trim())
                if (gemKey.isNotBlank()) vault.put(Provider.GEMINI, gemKey.trim())
                orKey = ""; groqKey = ""; gemKey = ""; info = "حُفظت المفاتيح المشفرة."
            }) { Text("حفظ المفاتيح") }
            Text("ترك الحقل فارغاً يبقي المفتاح المحفوظ كما هو.")
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(history) { item -> Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                    Text(if (item.role == "user") "أنت" else "AASER AI", style = MaterialTheme.typography.labelMedium)
                    Text(item.content)
                } } }
            }
            OutlinedTextField(prompt, { prompt = it }, Modifier.fillMaxWidth(), label = { Text("اكتب رسالتك") })
            Button(enabled = prompt.isNotBlank() && !busy, onClick = {
                val question = prompt.trim(); prompt = ""; busy = true
                scope.launch {
                    dao.insert(ChatMessage(role = "user", content = question))
                    try {
                        val reply = withContext(Dispatchers.IO) { ProviderEngine({ provider -> if (provider == Provider.GEMINI && !geminiFreeTierConfirmed) null else vault.get(provider) }).ask(question) }
                        dao.insert(ChatMessage(role = "assistant", content = reply.text))
                        info = "المزود: ${reply.provider} / ${reply.model}"
                    } catch (e: Exception) {
                        info = e.message ?: "تعذر إكمال الطلب"
                        dao.insert(ChatMessage(role = "assistant", content = info))
                    } finally { busy = false }
                }
            }) { Text(if (busy) "جارٍ التفكير..." else "إرسال") }
        }
        Text(info, style = MaterialTheme.typography.bodySmall)
    }
}
