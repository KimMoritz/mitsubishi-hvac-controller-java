package se.kimmoritz.hvac.controller.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import se.kimmoritz.hvac.controller.model.HvacSetting;
import se.kimmoritz.hvac.controller.model.PowerState;
import se.kimmoritz.hvac.controller.repository.HvacSettingRepository;
import se.kimmoritz.hvac.controller.repository.PowerStateRepository;
import se.kimmoritz.hvac.ir.Mitsubishi;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class HvacService {
    private static final Logger LOG = LoggerFactory.getLogger(HvacService.class);
    public static final String KEY_DEFAULT = "default";
    public static final String KEY_LAST = "last";
    private static final int POWER_ID = 0;

    private static final List<Integer> TEMPS = List.of(16, 17, 18, 19, 20, 21, 22, 23);

    private static final Map<String, Mitsubishi.FanMode> FAN_MODES = orderedMap(
            "Auto", Mitsubishi.FanMode.AUTO,
            "Speed1", Mitsubishi.FanMode.SPEED_1,
            "Speed2", Mitsubishi.FanMode.SPEED_2,
            "Speed3", Mitsubishi.FanMode.SPEED_3
    );

    private static final Map<String, Mitsubishi.ClimateMode> CLIMATE_MODES = orderedMap(
            "Hot", Mitsubishi.ClimateMode.HOT,
            "Cold", Mitsubishi.ClimateMode.COLD,
            "Auto", Mitsubishi.ClimateMode.AUTO,
            "Dry", Mitsubishi.ClimateMode.DRY
    );

    private static final Map<String, Mitsubishi.VanneHorizontalMode> HORIZONTAL_MODES = orderedMap(
            "Left", Mitsubishi.VanneHorizontalMode.LEFT,
            "MiddleLeft", Mitsubishi.VanneHorizontalMode.MIDDLE_LEFT,
            "Middle", Mitsubishi.VanneHorizontalMode.MIDDLE,
            "MiddleRight", Mitsubishi.VanneHorizontalMode.MIDDLE_RIGHT,
            "Right", Mitsubishi.VanneHorizontalMode.RIGHT,
            "Swing", Mitsubishi.VanneHorizontalMode.SWING,
            "NotSet", Mitsubishi.VanneHorizontalMode.NOT_SET
    );

    private static final Map<String, Mitsubishi.VanneVerticalMode> VERTICAL_MODES = orderedMap(
            "Auto", Mitsubishi.VanneVerticalMode.AUTO,
            "Bottom", Mitsubishi.VanneVerticalMode.BOTTOM,
            "MiddleBottom", Mitsubishi.VanneVerticalMode.MIDDLE_BOTTOM,
            "Middle", Mitsubishi.VanneVerticalMode.MIDDLE,
            "MiddleTop", Mitsubishi.VanneVerticalMode.MIDDLE_TOP,
            "Top", Mitsubishi.VanneVerticalMode.TOP
    );

    private final Mitsubishi mitsubishi;
    private final HvacSettingRepository settingRepository;
    private final PowerStateRepository powerRepository;

    public HvacService(
            Mitsubishi mitsubishi,
            HvacSettingRepository settingRepository,
            PowerStateRepository powerRepository
    ) {
        this.mitsubishi = mitsubishi;
        this.settingRepository = settingRepository;
        this.powerRepository = powerRepository;
    }

    public List<Integer> allowedTemps() { return TEMPS; }
    public List<String> allowedFanModes() { return List.copyOf(FAN_MODES.keySet()); }
    public List<String> allowedClimateModes() { return List.copyOf(CLIMATE_MODES.keySet()); }
    public List<String> allowedHorizontalModes() { return List.copyOf(HORIZONTAL_MODES.keySet()); }
    public List<String> allowedVerticalModes() { return List.copyOf(VERTICAL_MODES.keySet()); }

    @Transactional(readOnly = true)
    public HvacSetting getActiveSetting() {
        return settingRepository.findById(KEY_LAST)
                .or(() -> settingRepository.findById(KEY_DEFAULT))
                .orElseGet(() -> new HvacSetting(KEY_DEFAULT, 21, "Speed2", "Hot", "Middle", "Middle"));
    }

    @Transactional(readOnly = true)
    public boolean isPowerOn() {
        return powerRepository.findById(POWER_ID).map(PowerState::isPowerOn).orElse(false);
    }

    @Transactional
    public synchronized void applySettings(
            int temp,
            String fanMode,
            String climateMode,
            String vanneHorizontalMode,
            String vanneVerticalMode,
            String actor
    ) {
        if (!TEMPS.contains(temp)) {
            throw new IllegalArgumentException("Unsupported temperature: " + temp);
        }
        Mitsubishi.FanMode fan = requireOption(FAN_MODES, fanMode, "fan mode");
        Mitsubishi.ClimateMode climate = requireOption(CLIMATE_MODES, climateMode, "climate mode");
        Mitsubishi.VanneHorizontalMode horizontal = requireOption(HORIZONTAL_MODES, vanneHorizontalMode, "horizontal vane mode");
        Mitsubishi.VanneVerticalMode vertical = requireOption(VERTICAL_MODES, vanneVerticalMode, "vertical vane mode");

        HvacSetting last = settingRepository.findById(KEY_LAST)
                .orElseGet(() -> new HvacSetting(KEY_LAST, temp, fanMode, climateMode, vanneHorizontalMode, vanneVerticalMode));
        last.update(temp, fanMode, climateMode, vanneHorizontalMode, vanneVerticalMode);
        settingRepository.save(last);

        PowerState power = powerRepository.findById(POWER_ID).orElseGet(() -> new PowerState(POWER_ID, true));
        power.setPowerOn(true);
        powerRepository.save(power);

        LOG.info("AUDIT user={} action=SET_HVAC temp={} fan={} climate={} horiz={} vert={}",
                actor, temp, fanMode, climateMode, vanneHorizontalMode, vanneVerticalMode);

        mitsubishi.sendCommand(
                climate,
                temp,
                fan,
                vertical,
                horizontal,
                Mitsubishi.ISeeMode.ISEE_OFF,
                Mitsubishi.AreaMode.FULL,
                Mitsubishi.PowerfulMode.POWERFUL_OFF
        );
    }

    @Transactional
    public synchronized boolean togglePower(String actor) {
        PowerState power = powerRepository.findById(POWER_ID).orElseGet(() -> new PowerState(POWER_ID, false));
        boolean turnOn = !power.isPowerOn();

        if (turnOn) {
            HvacSetting active = getActiveSetting();
            Mitsubishi.FanMode fan = requireOption(FAN_MODES, active.getFanMode(), "fan mode");
            Mitsubishi.ClimateMode climate = requireOption(CLIMATE_MODES, active.getClimateMode(), "climate mode");
            Mitsubishi.VanneHorizontalMode horizontal = requireOption(HORIZONTAL_MODES, active.getVanneHorizontalMode(), "horizontal vane mode");
            Mitsubishi.VanneVerticalMode vertical = requireOption(VERTICAL_MODES, active.getVanneVerticalMode(), "vertical vane mode");

            LOG.info("AUDIT user={} action=POWER_ON temp={} fan={} climate={} horiz={} vert={}",
                    actor, active.getTemp(), active.getFanMode(), active.getClimateMode(),
                    active.getVanneHorizontalMode(), active.getVanneVerticalMode());

            mitsubishi.sendCommand(
                    climate,
                    active.getTemp(),
                    fan,
                    vertical,
                    horizontal,
                    Mitsubishi.ISeeMode.ISEE_OFF,
                    Mitsubishi.AreaMode.FULL,
                    Mitsubishi.PowerfulMode.POWERFUL_OFF
            );
        } else {
            LOG.info("AUDIT user={} action=POWER_OFF", actor);
            mitsubishi.powerOff();
        }

        power.setPowerOn(turnOn);
        powerRepository.save(power);
        return turnOn;
    }

    private static <T> T requireOption(Map<String, T> map, String key, String label) {
        T value = map.get(key);
        if (value == null) {
            throw new IllegalArgumentException("Unsupported " + label + ": " + key);
        }
        return value;
    }

    @SafeVarargs
    private static <T> Map<String, T> orderedMap(Object... pairs) {
        Map<String, T> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            @SuppressWarnings("unchecked")
            T value = (T) pairs[i + 1];
            map.put((String) pairs[i], value);
        }
        return Map.copyOf(new LinkedHashMap<>(map));
    }
}
