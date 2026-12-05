package com.spirosoft.ozebackend.energy.application.port.inbound;

import com.spirosoft.ozebackend.energy.application.port.outbound.ChargingWindowOutput;

public interface FindChargingWindow {
    <R> R execute(int hours, int days, ChargingWindowOutput<R> output);
}
