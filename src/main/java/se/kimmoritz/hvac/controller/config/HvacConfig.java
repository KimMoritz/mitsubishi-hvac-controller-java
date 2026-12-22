package se.kimmoritz.hvac.controller.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import se.kimmoritz.hvac.ir.GpioWaveTransmitter;
import se.kimmoritz.hvac.ir.LogLevel;
import se.kimmoritz.hvac.ir.LoggingWaveTransmitter;
import se.kimmoritz.hvac.ir.Mitsubishi;
import se.kimmoritz.hvac.ir.PigpioFfmTransmitter;

@Configuration
public class HvacConfig {
    private static final Logger LOG = LoggerFactory.getLogger(HvacConfig.class);

    @Bean
    public GpioWaveTransmitter gpioWaveTransmitter(HvacProperties properties) {
        if (properties.ir().usePigpio()) {
            LOG.info("Initializing pigpio FFM IR transmitter on GPIO pin {}", properties.ir().gpioPin());
            return new PigpioFfmTransmitter();
        }
        LOG.info("Initializing mock/logging IR transmitter on GPIO pin {} (set HVAC_IR_MODE=pigpio on Raspberry Pi)",
                properties.ir().gpioPin());
        return new LoggingWaveTransmitter();
    }

    @Bean
    public Mitsubishi mitsubishi(HvacProperties properties, GpioWaveTransmitter transmitter) {
        return new Mitsubishi(properties.ir().gpioPin(), LogLevel.ERRORS_ONLY, transmitter);
    }
}
