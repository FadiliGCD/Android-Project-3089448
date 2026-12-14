/android  : root folder project
    contains frontend in folder app/src/main/java/com/fadili/autocare/ui
    contains database in folder app/src/main/java/com/fadili/autocare/data/local
        /entity folder has the defined tables
        /dao folder has the SQLite instructions
        Autocardatabase.kt is the 
    contains          in folder app/src/main/java/com/fadili/autocare/domain/model
    contains sensors integration files in folder app/src/main/java/com/fadili/autocare/sensors
        /compass for compas intergration
        /location for gyryscop sensor inmtegration
        /motion for        sensor integration
    MainActivity.kt is the main source launching file
    the rest of files and folders are kotlin+java required libraries and instructions(Don't modify)

To run the app do: (path: Android-Project-3089448/android  )
1)start the android amulator
~/Android/Sdk/emulator/emulator -avd Medium_Phone_API_37.0
2)nstall the app
./gradlew installDebug \
  -Dorg.gradle.java.home=/usr/lib/jvm/java-21-openjdk-amd64 \
  --no-configuration-cache
3)Launch AutoCare
adb shell am start -n com.fadili.autocare/.MainActivity
