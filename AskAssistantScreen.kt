
package com.kidsworldtv.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.util.Locale

private fun offlineAnswer(question: String, language: String, age: String): String {
    val q = question.trim().lowercase()

    val math = Regex("""(\d+)\s*([+\-x*/])\s*(\d+)""").find(q)
    if (math != null) {
        val a = math.groupValues[1].toLong()
        val op = math.groupValues[2]
        val b = math.groupValues[3]

        val result = when (op) {
            "+" -> "$a + $b = ${a + b}"
            "-" -> "$a - $b = ${a - b}"
            "x", "*" -> "$a × $b = ${a * b}"
            "/" -> if (b.toLong() != 0L && a % b.toLong() == 0L)
                "$a ÷ $b = ${a / b.toLong()}"
            else "Division can give a remainder. Try another example."
            else -> ""
        }

        return if (language == "IsiZulu")
            "Masisebenze ndawonye! $result. Zama omunye umbuzo wezibalo!"
        else "Let's work it out together! $result. Try another maths question!"
    }

    val answer = when {
        listOf("hello", "hi", "sawubona").any { q.contains(it) } ->
            if (language == "IsiZulu") "Sawubona! Siyakwamukela. Singafunda ndawonye!"
            else "Hello, little learner! Welcome. Let's learn together!"

        listOf("planet", "solar system", "space").any { q.contains(it) } ->
            if (language == "IsiZulu")
                "Isimiso sonozungezilanga sineLanga namaplanethi ayisishiyagalombili. Umhlaba uyikhaya lethu."
            else "Our solar system has the Sun and eight planets. Earth is our home planet."

        listOf("animal", "lion", "elephant", "dog", "cat").any { q.contains(it) } ->
            if (language == "IsiZulu")
                "Izilwane ziyizidalwa eziphilayo. Zidinga ukudla, amanzi nendawo yokuhlala."
            else "Animals are living things. They need food, water and a safe place to live."

        listOf("plant", "tree", "flower", "grow").any { q.contains(it) } ->
            if (language == "IsiZulu")
                "Izitshalo zidinga amanzi, ukukhanya kwelanga nomoya ukuze zikhule."
            else "Plants need water, sunlight and air to grow."

        listOf("colour", "color", "red", "blue", "green", "yellow").any { q.contains(it) } ->
            if (language == "IsiZulu")
                "Imibala ikhona yonke indawo! Obomvu, oluhlaza, ophuzi noluhlaza okwesibhakabhaka."
            else "Colours are all around us! We can learn red, blue, green and yellow."

        listOf("water", "rain", "ocean").any { q.contains(it) } ->
            if (language == "IsiZulu")
                "Amanzi abalulekile kubantu, ezilwaneni nasezitshalweni. Kufanele siwonge."
            else "Water is important for people, animals and plants. We should not waste it."

        listOf("dictionary", "meaning", "what does").any { q.contains(it) } ->
            if (language == "IsiZulu")
                "Ngicela ubhale igama ofuna ukwazi incazelo yalo."
            else "Please type the word whose meaning you would like to learn."

        listOf("math", "maths", "add", "plus", "subtract").any { q.contains(it) } ->
            if (language == "IsiZulu")
                "Izibalo zisisiza ukubala. Isibonelo: 2 + 3 = 5. Zama ukubhala isibalo sakho."
            else "Maths helps us count and solve problems. For example: 2 + 3 = 5. Try typing your calculation."

        listOf("science", "scientist", "experiment").any { q.contains(it) } ->
            if (language == "IsiZulu")
                "Isayensi isisiza ukuqonda umhlaba, izitshalo, izilwane nezinto ezisizungezile."
            else "Science helps us understand the world, plants, animals and things around us."

        listOf("english", "isiZulu", "language", "word").any { q.contains(it) } ->
            if (language == "IsiZulu")
                "Ukufunda ulimi kusisiza ukukhuluma, ukufunda nokubhala. Zama igama elisha nsuku zonke."
            else "Learning a language helps us speak, read and write. Try learning a new word every day."

        else -> if (language == "IsiZulu")
            "Umbuzo omuhle! Angikabi nayo impendulo yalowo mbuzo kulabhulali yami engaxhunyiwe ku-inthanethi. Zama umbuzo olula ngezilwane, izitshalo, imibala, umkhathi noma izibalo."
        else
            "Great question! I don't have that answer in my offline learning library yet. Try a question about animals, plants, colours, space or maths."
    }

    return if (age == "4–6 years") answer else answer +
        if (language == "IsiZulu") " Qhubeka ubuze futhi ufunde!" 
        else " Keep asking questions and learning!"
}

@Composable
fun AskAssistantScreen(
    language: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var question by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("4–6 years") }
    var message by remember { mutableStateOf("") }
    var ttsReady by remember { mutableStateOf(false) }

    val tts = remember {
        TextToSpeech(context.applicationContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }
    }

    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    fun askQuestion(value: String) {
        if (value.isBlank()) {
            message = if (language == "IsiZulu")
                "Bhala umbuzo wakho kuqala."
            else "Please type a question first."
            return
        }
        answer = offlineAnswer(value, language, age)
        message = ""
    }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull().orEmpty()

        if (spoken.isNotBlank()) {
            question = spoken
            askQuestion(spoken)
        } else {
            message = "I could not hear that. Please try again."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            try {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE,
                        if (language == "IsiZulu") "zu-ZA" else "en-US"
                    )
                    putExtra(
                        RecognizerIntent.EXTRA_PROMPT,
                        if (language == "IsiZulu") "Buza umbuzo wakho"
                        else "Ask your question"
                    )
                }
                speechLauncher.launch(intent)
            } catch (_: Exception) {
                message = "Voice recognition is not available on this phone."
            }
        } else {
            message = "Microphone permission was not granted."
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TextButton(onClick = onBack) {
                Text("← Back to Kids World TV")
            }

            Text(
                "🤖 Ask Kids World TV",
                fontSize = 27.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                if (language == "IsiZulu")
                    "Umsizi wakho wokufunda!"
                else "Your friendly learning assistant!",
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            Text(
                if (language == "IsiZulu") "Khetha iqembu lobudala"
                else "Choose your age group",
                fontWeight = FontWeight.Bold
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("4–6 years", "7–9 years", "10–12 years").forEach { group ->
                    FilterChip(
                        selected = age == group,
                        onClick = { age = group },
                        label = { Text(group) }
                    )
                }
            }
        }

        item {
            Text(
                if (language == "IsiZulu") "Ungathanda ukubuza ini?"
                else "What would you like to ask?",
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4,
                placeholder = {
                    Text(
                        if (language == "IsiZulu")
                            "Bhala umbuzo wakho..."
                        else "Type your question..."
                    )
                },
                shape = RoundedCornerShape(16.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { askQuestion(question) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (language == "IsiZulu") "Buza" else "Ask")
                }

                OutlinedButton(
                    onClick = {
                        if (ContextCompat.checkSelfPermission(
                                context, Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                        ) {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("🎤 Speak")
                }
            }

            if (message.isNotBlank()) {
                Text(message, color = MaterialTheme.colorScheme.error)
            }
        }

        if (answer.isNotBlank()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            if (language == "IsiZulu")
                                "Impendulo yami"
                            else "Your learning answer",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(answer, fontSize = 17.sp)

                        Button(
                            onClick = {
                                if (ttsReady) {
                                    val locale = if (language == "IsiZulu")
                                        Locale("zu", "ZA") else Locale.US
                                    val result = tts.setLanguage(locale)

                                    if (result != TextToSpeech.LANG_MISSING_DATA &&
                                        result != TextToSpeech.LANG_NOT_SUPPORTED
                                    ) {
                                        tts.speak(
                                            answer,
                                            TextToSpeech.QUEUE_FLUSH,
                                            null,
                                            "kids_answer"
                                        )
                                    } else {
                                        message = "This voice is not installed on your phone."
                                    }
                                } else {
                                    message = "Voice is still loading. Try again."
                                }
                            }
                        ) {
                            Text("🔊 Listen to answer")
                        }

                        OutlinedButton(onClick = {
                            tts.stop()
                            question = ""
                            answer = ""
                            message = ""
                        }) {
                            Text(if (language == "IsiZulu") "Buza futhi" else "Ask another question")
                        }
                    }
                }
            }
        }

        item {
            Text(
                if (language == "IsiZulu")
                    "Imodi engaxhunyiwe ku-inthanethi: izimpendulo ezitholakala kulabhulali kuphela. Cela usizo lomzali uma ungatholi impendulo."
                else
                    "Offline learning mode: answers come from the built-in library. Ask a parent or teacher for help if an answer is missing.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
