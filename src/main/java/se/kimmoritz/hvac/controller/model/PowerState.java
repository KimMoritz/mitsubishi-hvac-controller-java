package se.kimmoritz.hvac.controller.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "power_state")
public class PowerState {

    @Id
    private Integer id;

    @Column(nullable = false)
    private boolean powerOn;

    protected PowerState() {}

    public PowerState(Integer id, boolean powerOn) {
        this.id = id;
        this.powerOn = powerOn;
    }

    public Integer getId() { return id; }
    public boolean isPowerOn() { return powerOn; }
    public void setPowerOn(boolean powerOn) { this.powerOn = powerOn; }
}
