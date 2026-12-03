package com.spirosoft.ozebackend.application.port.outbound;

import com.spirosoft.ozebackend.domain.model.ChargingWindow;

public interface ChargingWindowOutput<R> {
    R found(ChargingWindow window);
    R noWindow();
}
