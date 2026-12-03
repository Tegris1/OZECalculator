package com.spirosoft.ozebackend.application.port.inbound;

import java.util.List;

public interface FindDailyMix {
    List<DailyGenerationMix> getSlotsForDays();
}