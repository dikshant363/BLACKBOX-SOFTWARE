idf_component_register(
    SRCS
        "main.c"
        "wav_format.c"
        "battery_math.c"
        "recorder_sm.c"
        "gps_nmea.c"
    INCLUDE_DIRS "."
    REQUIRES
        driver
        esp_adc
        esp_driver_i2s
        esp_driver_gpio
        esp_driver_spi
        fatfs
        sdmmc
)
