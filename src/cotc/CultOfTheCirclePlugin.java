package cotc;

import cotc.events.CircleCultistBarEventCreator;
import com.fs.starfarer.api.BaseModPlugin;
import com.fs.starfarer.api.impl.campaign.intel.bar.events.BarEventManager;

public class CultOfTheCirclePlugin extends BaseModPlugin {
    @Override
    public void onGameLoad(boolean newGame) {
        BarEventManager barEventManager = BarEventManager.getInstance();
        barEventManager.addEventCreator(new CircleCultistBarEventCreator());
    }
}