# 24x7 AI WhatsApp Agent

## Overview
The 24x7 AI WhatsApp Agent is an Android application that integrates with WhatsApp to provide an AI-powered chatbot. The app allows users to control a WhatsApp bot that can operate autonomously, interact with users, and log interactions. It uses APIs like Gemini, Deepgram, and ElevenLabs for AI functionalities, and supports features like internet detection, shadow mode, and Google Sheets logging.

The project consists of two main repositories:
- **[Control Panel APK](https://github.com/ExploitTheLoop/24x7AiWhatsappAgent)**: An Android app built using Java and Android Studio to manage the WhatsApp bot.
- **[Server APIs](https://github.com/ExploitTheLoop/Server-Whatsappbot)**: Backend APIs that the control panel interacts with to manage bot operations.

A demo of the project can be viewed on [YouTube](https://www.youtube.com/watch?v=lvwuYuEHyA8).

## Features
- **Signup and Configuration**:
  - Sign up using API keys for Gemini, Deepgram, and ElevenLabs.
  - Configure ElevenLabs Voice ID, Google Sheet ID, and a personality prompt for the bot.
  - After configuration, a QR code is generated for WhatsApp login.
  - Scan the QR code to log in and start controlling the bot.

- **Shadow Mode**:
  - The bot activates automatically when the phone screen is off and locked, allowing it to operate in the background.

- **Internet Detection Mode**:
  - The bot activates when the device disconnects from the internet, ensuring it can respond to messages even during network disruptions.

- **Google Sheets Logging**:
  - Important messages exchanged by the AI with users are logged into a specified Google Sheet.
  - Notifications are sent to the user for important messages.

- **Assistant Controls**:
  - Monitor bot activity (e.g., Active Bots, Total Views, Messages).
  - Toggle features like Internet Detection Mode, Shadow Mode, and notifications for important messages.

## Requirements
- Android device with WhatsApp installed.
- API keys for Gemini, Deepgram, and ElevenLabs.
- A Google Sheet ID for logging messages.
- Java and Android Studio for building the APK.

## Setup
1. Open the project in Android Studio.
2. Build the APK and install it on your Android device.
3. Configure API keys, Voice ID, Google Sheet ID, and personality prompt.
4. Scan the generated QR code with WhatsApp to link the bot.

## License
This project is licensed under the MIT License.
