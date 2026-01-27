# 📱 Multimodal Smartphone Data Acquisition for ARAS (Android App)

An Android application for multimodal data acquisition (IMU, AHRS, GPS) and video recording, developed to support research and development of Advanced Rider Assistance Systems (ARAS). The application logs smartphone sensor data into synchronized CSV files and records video in MP4 format, generating datasets for driver behavior analysis, fall detection, surface classification, and other related studies.

---

## 🎯 Overview / Objective

This application was designed to:

- Capture real-time data from accelerometer, gyroscope, AHRS (roll/pitch/yaw), and GPS sensors.  
- Record video synchronized with sensor data.
- Store logs in session-organized directories for posterior analysis and dataset publication.

It is specifically tailored for research in rider assistance systems, motion analysis, and safety perception studies.

---

## 📁 Repository Structure
├─ app/ # Android Source Code (Android Studio project)  
├─ gradle/  
├─ .gitignore  
├─ build.gradle.kts  
├─ gradle.properties  
├─ gradlew  
├─ gradlew.bat  
├─ settings.gradle.kts  
├─ LICENSE  
└─ README.md  


---

## ⚙️ Key Features

- Real-time data readings for:
  - Accelerometer (ACEL)
  - Gyroscope (GYRO)
  - AHRS (roll, pitch, yaw)
  - GPS (lat, lon, speed)
- Synchronized recording: Simultaneous CSV data logging and MP4 video encoding
- Automated organization: Recordings are automatically structured into directories: `RiderData/Collection_dd_mm_yy_hh_mm_ss/`  
- User Interface: Streamlined interface for starting and stopping data collection.
- Data Export: Optimized for offline analysis and processing.

---

## 🧾 Data Format (CSV)

Each entry in the CSV file follows the format:

ACEL,Timestamp,accX,accY,accZ  
GYRO,Timestamp,gyrX,gyrY,gyrZ  
AHRS,Timestamp,roll,pitch,yaw  
GPS,Timestamp,lat,lon,spd


### 📌 Sample Data Entries

ACEL,1625059200123,0.12,-9.81,0.03  
GYRO,1625059200125,0.001,0.002,-0.003  
AHRS,1625059200150,1.3,-0.5,180.0  
GPS,1625059201000,41.3005,-7.7480,12.4


---

## 🧰 Requirements / Dependencies

- Android Studio  
- Android SDK  
- Java JDK 11+  
- Required Android Permissions:
  - `CAMERA`
  - `WRITE_EXTERNAL_STORAGE`
  - `ACCESS_FINE_LOCATION`
  - `RECORD_AUDIO`
- (Optional) External libraries can be specified in `build.gradle.kts`

---

## 🚀 Build & Execution (CLI / Android Studio)

1. Open the project folder in Android Studio (`app/`)  
2. Verify `build.gradle.kts` and configure the SDK/JDK as required  
3. Connect a physical Android device  
4. Build and run the application  

---

## 📦 Releases

Compiled application versions (APK) are available for testing and direct deployment:

- Last Version: [v2.0.0](https://github.com/ppxdpp17/RiderData/releases/tag/v2.0.0)
- Release History: Available in the [Releases](https://github.com/ppxdpp17/RiderData/releases) section

---

<!--## 📸 Screenshots

Abaixo estão algumas imagens da aplicação em funcionamento:

| Tela Principal | Visualização de Sensores | Gravação de Vídeo |
|----------------|---------------------------|-------------------|
| ![Main](https://github.com/seu-repositorio/assets/main_screen.png) | ![Sensors](https://github.com/seu-repositorio/assets/sensors.png) | ![Video](https://github.com/seu-repositorio/assets/video_recording.png) |

---
-->
