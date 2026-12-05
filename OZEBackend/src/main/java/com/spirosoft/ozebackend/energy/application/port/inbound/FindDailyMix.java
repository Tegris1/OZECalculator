package com.spirosoft.ozebackend.energy.application.port.inbound;

import java.util.List;

public interface FindDailyMix {
    List<DailyGenerationMix> getSlotsForDays();
}