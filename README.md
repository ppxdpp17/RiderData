# 📱 Multimodal Smartphone Data Acquisition for ARAS (Android App)

Aplicação Android para recolha de dados multimodais (IMU, AHRS, GPS) e vídeo, desenvolvida para apoiar estudos e desenvolvimento de Advanced Rider Assistance Systems (ARAS). A app regista sensores do smartphone em ficheiros CSV sincronizados e grava vídeo em MP4, gerando conjuntos de dados para análise de comportamento do condutor, deteção de quedas, classificação de superfície, entre outros.

---

## 🎯 Visão geral / Objetivo

Esta aplicação foi desenvolvida para:

- Capturar dados de acelerómetro, giroscópio, AHRS (roll/pitch/yaw) e GPS em tempo-real  
- Gravar vídeo sincronizado com os dados de sensores  
- Guardar os registos em ficheiros organizados por sessão para posterior análise e publicação de datasets  

É ideal para investigação em sistemas de assistência ao condutor, análise de movimentos e estudos de percepção de segurança.

---

## 📁 Estrutura atual do repositório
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

## ⚙️ Funcionalidades principais

- Leitura em tempo-real de:
  - Acelerómetro (ACEL)
  - Giroscópio (GYRO)
  - AHRS (roll, pitch, yaw)
  - GPS (lat, lon, velocidade)
- Gravação sincronizada de dados em CSV e vídeo em MP4  
- Organização automática das gravações em pastas `RiderData/Collection_dd_mm_yy_hh_mm_ss/`  
- Interface simples para iniciar/parar recolha  
- Exportável para análise offline  

---

## 🧾 Formato dos dados (CSV)

Cada linha do CSV segue o formato:

ACEL,Timestamp,accX,accY,accZ 
GYRO,Timestamp,gyrX,gyrY,gyrZ 
AHRS,Timestamp,roll,pitch,yaw 
GPS,Timestamp,lat,lon,spd


### 📌 Exemplo de linhas reais

ACEL,1625059200123,0.12,-9.81,0.03 
GYRO,1625059200125,0.001,0.002,-0.003 
AHRS,1625059200150,1.3,-0.5,180.0 
GPS,1625059201000,41.3005,-7.7480,12.4


---

## 🧰 Requisitos / Dependências

- Android Studio  
- Android SDK  
- Java JDK 11+  
- Permissões Android necessárias:
  - `CAMERA`
  - `WRITE_EXTERNAL_STORAGE`
  - `ACCESS_FINE_LOCATION`
  - `RECORD_AUDIO`
- (Opcional) Bibliotecas externas podem ser indicadas no `build.gradle.kts`

---

## 🚀 Build & execução (linha de comandos / Android Studio)

1. Abrir a pasta do projecto no Android Studio (`app/`)  
2. Verificar o `build.gradle.kts` e configurar o SDK/JDK conforme necessário  
3. Ligar um dispositivo Android físico (recomendado para sensores reais) ou usar emulador  
4. Executar a app  

---

## 📦 Releases

Versões compiladas da aplicação (APK) disponíveis para testes e uso direto:

- Última versão: [v2.0.0](https://github.com/seu-repositorio/releases)
- Histórico completo disponível na secção [Releases](https://github.com/seu-repositorio/releases)

---

## 📸 Screenshots

Abaixo estão algumas imagens da aplicação em funcionamento:

| Tela Principal | Visualização de Sensores | Gravação de Vídeo |
|----------------|---------------------------|-------------------|
| ![Main](https://github.com/seu-repositorio/assets/main_screen.png) | ![Sensors](https://github.com/seu-repositorio/assets/sensors.png) | ![Video](https://github.com/seu-repositorio/assets/video_recording.png) |

---

