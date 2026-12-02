package com.spirosoft.ozebackend.application.port.inbound;

import com.spirosoft.ozebackend.application.port.outbound.ChargingWindowOutput;

public interface FindChargingWindow {
    <R> R execute(int hours, ChargingWindowOutput<R> output);
}
