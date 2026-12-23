# 📱 Multimodal Smartphone Data Acquisition for ARAS (Android App)

Android application that logs smartphone sensor data (accelerometer, gyroscope, rotation-vector orientation, fused location) to time-stamped CSV files and records concurrent video in MP4 format. It was developed to support research on Advanced Rider Assistance Systems (ARAS) and was used to acquire the dataset published at https://doi.org/10.5281/zenodo.18305812.

See the companion article for more in-depth analysis.

---

## ⚙️ Sensors and configuration

| Stream | Android API | Rate |
|---|---|---|
| ACEL | Sensor.TYPE_ACCELEROMETER (specific force, gravity included) | ≈403 Hz |
| GYRO | Sensor.TYPE_GYROSCOPE | ≈403 Hz |
| AHRS | Sensor.TYPE_ROTATION_VECTOR → getOrientation() | ≈202 Hz |
| GPS | FusedLocationProviderClient (HIGH_ACCURACY, 500 ms requested) | ≈1 Hz |

All listeners use SENSOR_DELAY_FASTEST. Timestamps are Unix epoch ms: SensorEvent.timestamp/1e6 + bootTimeOffset (1 ms resolution). 
Calibration (Settings): device flat, screen up, 500 samples; gyroscope offsets on 3 axes, accelerometer offsets on X and Y only.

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

## 🧾 Data Format (CSV)

Each entry in the CSV file follows the format:

Sensor,Timestamp,Value_X,Value_Y,Value_Z  
ACEL,Timestamp,accX,accY,accZ      &emsp;&emsp;(m/s², smartphone frame)  
GYRO,Timestamp,gyrX,gyrY,gyrZ      &emsp;&emsp;(rad/s, smartphone frame)  
AHRS,Timestamp,pitch,roll,yaw      &emsp;&emsp;(degrees, device Euler angles, not vehicle angles)  
GPS,Timestamp,lat,lon,spd          &emsp;&emsp;(decimal degrees, km/h; fused location)


### 📌 Sample Data Entries

ACEL,1625059200123,0.12,-9.81,0.03  
GYRO,1625059200125,0.001,0.002,-0.003  
AHRS,1625059200150,1.3,-0.5,180.0  
GPS,1625059201000,41.3005,-7.7480,12.4


---

## 🚀 Build and Requirements 
Open the repository root in Android Studio, connect a physical device, build and run.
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

## 📦 Releases

Compiled application versions (APK) are available for testing and direct deployment:

- Last Version: [v4](https://github.com/ppxdpp17/RiderData/releases/tag/v4)
- Release History: Available in the [Releases](https://github.com/ppxdpp17/RiderData/releases) section

---

## Citation
Please cite the dataset (DOI above) and the companion article [].
License: GPL-3.0.
