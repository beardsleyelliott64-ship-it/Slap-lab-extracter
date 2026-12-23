package com.phantom.questpatcher;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
  @Override
  public void onCreate(android.os.Bundle savedInstanceState) {
    registerPlugin(DeviceBridgePlugin.class);
    super.onCreate(savedInstanceState);
  }
}
