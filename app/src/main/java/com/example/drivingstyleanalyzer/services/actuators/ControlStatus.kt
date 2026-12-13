package com.example.drivingstyleanalyzer.services.actuators

/** State of the remote (Firebase) control channel. */
enum class ControlStatus { INACTIVE, LISTENING, MISSING, READY, INVALID, ERROR }
