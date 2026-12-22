package se.kimmoritz.hvac.controller.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import se.kimmoritz.hvac.controller.model.HvacSetting;

public interface HvacSettingRepository extends JpaRepository<HvacSetting, String> {
}
