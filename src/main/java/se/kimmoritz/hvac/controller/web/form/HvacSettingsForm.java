package se.kimmoritz.hvac.controller.web.form;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public class HvacSettingsForm {

    @Min(value = 16, message = "Temperature must be at least 16°C")
    @Max(value = 23, message = "Temperature must be at most 23°C")
    private int temp = 21;

    @NotBlank(message = "Fan mode is required")
    private String fanMode = "Speed2";

    @NotBlank(message = "Climate mode is required")
    private String climateMode = "Hot";

    @NotBlank(message = "Horizontal vane mode is required")
    private String vanneHorizontalMode = "Middle";

    @NotBlank(message = "Vertical vane mode is required")
    private String vanneVerticalMode = "Middle";

    public int getTemp() { return temp; }
    public void setTemp(int temp) { this.temp = temp; }

    public String getFanMode() { return fanMode; }
    public void setFanMode(String fanMode) { this.fanMode = fanMode; }

    public String getClimateMode() { return climateMode; }
    public void setClimateMode(String climateMode) { this.climateMode = climateMode; }

    public String getVanneHorizontalMode() { return vanneHorizontalMode; }
    public void setVanneHorizontalMode(String vanneHorizontalMode) { this.vanneHorizontalMode = vanneHorizontalMode; }

    public String getVanneVerticalMode() { return vanneVerticalMode; }
    public void setVanneVerticalMode(String vanneVerticalMode) { this.vanneVerticalMode = vanneVerticalMode; }
}
