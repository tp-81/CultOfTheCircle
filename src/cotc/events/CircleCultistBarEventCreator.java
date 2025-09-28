package cotc.events;

import com.fs.starfarer.api.impl.campaign.intel.bar.events.BaseBarEventCreator;
import com.fs.starfarer.api.impl.campaign.intel.bar.PortsideBarEvent;

public class CircleCultistBarEventCreator extends BaseBarEventCreator {

    public CircleCultistBarEventCreator() {
    }

    @Override
    public PortsideBarEvent createBarEvent() {
        return new CircleCultistBarEvent();
    }

    @Override
    public String getBarEventId() {
        return CircleCultistBarEvent.BAR_EVENT_ID;
    }

    // For testing - very high weight
    public float getBarEventFrequencyWeight() {
        if (CircleCultistBarEvent.COTC_TEST) {
            return 1000000f; // very high to ensure it appears
        } else {
            return super.getBarEventFrequencyWeight();
        }
    }

    // Using same values for timeouts as the historian event.
    @Override
    public float getBarEventActiveDuration() {
        return 15.0F + (float) Math.random() * 15.0F;
    }

    @Override
    public float getBarEventTimeoutDuration() {
        return Math.max(0.0F, 30.0F - (float) Math.random() * 40.0F);
    }

    @Override
    public float getBarEventAcceptedTimeoutDuration() {
        return 30.0F + (float) Math.random() * 30.0F;
    }

    @Override
    public boolean wasAutoAdded() {
        return true; // lets the manager know this creator was registered automatically
    }
}
