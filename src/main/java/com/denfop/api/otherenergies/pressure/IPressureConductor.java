package com.denfop.api.otherenergies.pressure;


import com.denfop.api.energy.networking.ConductorInfo;

public interface IPressureConductor extends IPressureAcceptor, IPressureEmitter {


    void removeConductor();

    void update_render();
    InfoCable getCable();

    void setCable(InfoCable cable);

    ConductorInfo getConductor();
}

