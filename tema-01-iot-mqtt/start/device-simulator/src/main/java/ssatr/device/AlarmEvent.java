package ssatr.device;

/** Instantaneu al măsurătorii care a declanșat evenimentul. */
record AlarmEvent(double temperature, double threshold, long arrivalNanos) { }
