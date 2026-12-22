package se.kimmoritz.hvac.controller.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "settings")
public class HvacSetting {

    @Id
    @Column(name = "setting_key", length = 16)
    private String key;

    @Column(nullable = false)
    private int temp;

    @Column(nullable = false, length = 16)
    private String fanMode;

    @Column(nullable = false, length = 16)
    private String climateMode;

    @Column(nullable = false, length = 24)
    private String vanneHorizontalMode;

    @Column(nullable = false, length = 24)
    private String vanneVerticalMode;

    protected HvacSetting() {}

    public HvacSetting(
            String key,
            int temp,
            String fanMode,
            String climateMode,
            String vanneHorizontalMode,
            String vanneVerticalMode
    ) {
        this.key = key;
        this.temp = temp;
        this.fanMode = fanMode;
        this.climateMode = climateMode;
        this.vanneHorizontalMode = vanneHorizontalMode;
        this.vanneVerticalMode = vanneVerticalMode;
    }

    public String getKey() { return key; }
    public int getTemp() { return temp; }
    public String getFanMode() { return fanMode; }
    public String getClimateMode() { return climateMode; }
    public String getVanneHorizontalMode() { return vanneHorizontalMode; }
    public String getVanneVerticalMode() { return vanneVerticalMode; }

    public void update(int temp, String fanMode, String climateMode, String vanneHorizontalMode, String vanneVerticalMode) {
        this.temp = temp;
        this.fanMode = fanMode;
        this.climateMode = climateMode;
        this.vanneHorizontalMode = vanneHorizontalMode;
        this.vanneVerticalMode = vanneVerticalMode;
    }
}
