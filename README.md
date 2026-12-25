# Liquid AI – Your Personal AI Voice & Vision Assistant

A next-generation native Android AI assistant built with **Kotlin and Jetpack Compose**, combining intelligent voice conversations and real-time camera-based AI interaction in a beautiful Liquid Glass interface.

## ✨ Overview

Liquid AI brings together two powerful AI experiences in one Android application:

- **AI Voice Assistant:** Have natural conversations, ask questions using your voice or text, and receive intelligent AI-generated spoken responses powered by Groq.
- **Gemini Live Camera AI:** Interact with AI through your camera. Show objects, surroundings, or anything in front of your camera and talk with AI about what it sees, powered by the Gemini API.

Talk naturally, show the world around you, and get intelligent AI assistance.

## 🚀 Features

- **AI Voice Conversations** – Intelligent AI responses powered by Groq GPT-OSS models.
- **Real-Time Voice Interaction** – Speak naturally and interact with your AI assistant.
- **Speech Recognition** – Convert spoken questions into text using Android SpeechRecognizer.
- **AI Voice Responses** – Listen to AI-generated answers using Android TextToSpeech.
- **Gemini Live Camera AI** – Camera-based AI interaction with visual understanding powered by Gemini API.
- **Real-Time Camera Interaction** – Show your surroundings and ask AI questions about what it sees.
- **Liquid Glass UI** – Modern glass-inspired interface with custom Jetpack Compose components.
- **Animated AI Orb** – Dynamic visual feedback for assistant states.
- **Conversation History** – Save and revisit previous conversations.
- **Local Database** – Store conversations using Room Database.
- **Voice Settings** – Customize available voice preferences, speed and pitch.
- **Multilingual Prompts** – Support for English, Hindi and Gujarati response instructions.
- **Automatic APK Builds** – GitHub Actions workflow for automated Android APK generation.

## 🛠️ Tech Stack

| Technology | Purpose |
|---|---|
| Kotlin | Main programming language |
| Jetpack Compose | UI development |
| Material 3 | UI components |
| Groq API | AI text generation |
| GPT-OSS | AI language models |
| Gemini API | Camera-based AI integration |
| Android SpeechRecognizer | Voice input |
| Android TextToSpeech | Voice output |
| Room Database | Local conversation storage |
| DataStore | User preferences |
| CameraX | Camera functionality |
| Coroutines & Flow | Asynchronous operations |
| Gradle | Build system |
| GitHub Actions | Automated APK builds |

## 📱 Screens & Interface

The application includes:

- Home screen
- AI voice conversation screen
- Animated assistant interface
- Gemini live camera interface
- Real-time camera AI interaction
- Conversation history
- Voice and audio settings

## ⚙️ Setup & Installation

### Requirements

- Android Studio
- Android SDK
- JDK 21 (for the provided CI build configuration)
- Android device running Android 7.0 or later
- Groq API key
- Gemini API key (for camera-based AI functionality)

### 1. Clone the repository

```bash
git clone https://github.com/YOUR_USERNAME/liquid-ai-android.git
```

### 2. Open the project

Open the cloned folder in Android Studio and allow Gradle to sync.

### 3. Configure API keys

Launch the application and open Settings.

- Add your Groq API key for AI voice conversations.
- Add your Gemini API key for live camera AI functionality.

Never commit personal API keys or secrets to GitHub.

### 4. Build the APK

Run:

```bash
gradle assembleDebug
```

The generated APK will be located at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## 🔐 Permissions

Liquid AI uses the following Android permissions:

- Internet – AI API communication.
- Record Audio – Voice recognition and microphone input.
- Camera – Live camera AI functionality.
- Modify Audio Settings – Audio interaction, where required.

## 🏗️ Project Structure

```text
Liquid-AI/
│
├── app/
│   └── src/main/
│       ├── java/com/example/
│       │   ├── ai/
│       │   │   └── AiRepository.kt
│       │   │
│       │   ├── data/
│       │   │   ├── local/
│       │   │   ├── preferences/
│       │   │   └── repository/
│       │   │
│       │   ├── ui/
│       │   │   ├── components/
│       │   │   ├── navigation/
│       │   │   ├── screens/
│       │   │   └── theme/
│       │   │
│       │   ├── viewmodel/
│       │   ├── voice/
│       │   ├── MainActivity.kt
│       │   └── LiveCameraActivity.kt
│       │
│       └── res/
│
├── .github/
│   └── workflows/
│       └── build.yml
│
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
└── README.md
```

## 🔄 Automated APK Builds

This repository includes a GitHub Actions workflow.

When code is pushed to GitHub, the workflow:

1. Checks out the repository.
2. Sets up Java.
3. Generates a debug signing key.
4. Builds the Android APK.
5. Uploads the APK as a downloadable workflow artifact.

You can also trigger the workflow manually from GitHub Actions.

## 🛣️ Future Improvements

- Faster real-time AI voice conversations.
- Improved Gemini camera interaction.
- More reliable speech recognition.
- Better voice interruption handling.
- Enhanced API key security.
- Improved connection recovery.
- Additional language and voice options.
- Expanded automated testing.

## 🤝 Contributing

Contributions, ideas, bug reports, and feature suggestions are welcome.

Feel free to fork this repository and submit a pull request.

## 📄 License

Choose an open-source license before distributing the project. No license is currently included in this repository.

---

**Liquid AI – Talk. See. Understand. In Real Time.**
