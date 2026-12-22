package se.kimmoritz.hvac.controller.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import se.kimmoritz.hvac.controller.model.PowerState;

public interface PowerStateRepository extends JpaRepository<PowerState, Integer> {
}
