package com.denfop.api.widget;


public class ButtonListSliderWidget {
    public interface GuiResponder {
        void setEntryValue(int id, boolean value);

        void setEntryValue(int id, float value);

        void setEntryValue(int id, String value);
    }
}
