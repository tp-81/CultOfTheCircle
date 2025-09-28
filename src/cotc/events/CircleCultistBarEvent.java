package cotc.events;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.util.Misc;
import com.fs.starfarer.api.campaign.comm.IntelInfoPlugin;
import com.fs.starfarer.api.campaign.comm.IntelManagerAPI;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.StarSystemAPI;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.impl.campaign.ids.Ranks;
import com.fs.starfarer.api.impl.campaign.intel.bar.events.BaseBarEventWithPerson;
import com.fs.starfarer.api.impl.campaign.rulecmd.AddRemoveCommodity;
import com.fs.starfarer.api.impl.campaign.intel.misc.GateIntel;
import com.fs.starfarer.api.impl.campaign.ids.Entities;
import com.fs.starfarer.api.characters.FullName;
import com.fs.starfarer.api.characters.FullName.Gender;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Map;


public class CircleCultistBarEvent extends BaseBarEventWithPerson {

    private Boolean encounterCompleted = false;
    private Boolean informCultistVanished = true;
    private Integer cultistPrice; // use Integer (nullable), not int

    public static final String BAR_EVENT_ID  = "cotc_cultist_event";
    public static final Boolean COTC_TEST = false;
    private enum OptionId {
        LISTEN,
        LEAVE
    }

    public CircleCultistBarEvent() {
        super();
    }

    @Override
    public String getBarEventId() {
        return BAR_EVENT_ID ;
    }

    @Override
    public boolean isAlwaysShow() {
        return COTC_TEST;
    }

    @Override
    public boolean shouldShowAtMarket(MarketAPI market) {
        return unknownGateExists();
    }

    // ========================================================================
    //      Displaying event texts and choices at markets
    // ========================================================================    
    @Override
    public void addPromptAndOption(InteractionDialogAPI dialog, Map<String, MemoryAPI> memoryMap) {
        if (!unknownGateExists()) {
            return;
        }

        this.regen(dialog.getInteractionTarget().getMarket());

        if (!this.encounterCompleted) {
            dialog.getTextPanel().addPara("A " + getManOrWoman() + " robed in layers of gray and white cloth sits apart from the usual bustle of the bar, eyes downcast but posture oddly commanding. A faint symbol—circles within circles—has been chalked onto the table before " + getHimOrHer() + ". Whispers ripple among the patrons: a devotee of the Great Circle is here.");
            dialog.getOptionPanel().addOption("Approach the Cultist of the Great Circle", this);
        } else if (this.informCultistVanished) {
            dialog.getTextPanel().addPara("When next you look up from the map, the cultist is gone. No trace remains save for the faint chalk-rings upon the table and the curious chill of absence. The patrons resume their chatter as though nothing unusual had transpired.");
            this.informCultistVanished = false;
        }
    }

    @Override
    public void init(InteractionDialogAPI dialog, Map<String, MemoryAPI> memoryMap) {
        super.init(dialog, memoryMap);

        dialog.getVisualPanel().showPersonInfo(person, true);

        options.clearOptions();

        if (!this.encounterCompleted && this.done) {
            this.done = false;
        }

        Integer price = getCultistPrice();

        text.addPara(
            "Drawn by curiosity - or perhaps by some subtler pull - you approach the robed figure. " + Misc.ucFirst(getHisOrHer()) + " head tilts just slightly as you arrive, as if " + getHeOrShe() + " had expected you. Without preamble, " + getHeOrShe() + " speaks: %s",
            Misc.getGrayColor(),
            "\"All things return to the Circle. All things may be known through its arc. Yet knowledge demands tribute.\""
        );

        text.addPara(
            Misc.ucFirst(getHeOrShe()) + " produces a small talisman of concentric rings, polished smooth by time and handling, and sets it upon the table. %s",
            Misc.getGrayColor(),
            "\"The Circle offers you revelation: the location of a hidden gate, unmarked upon your charts. In return, you shall render unto the Circle what is owed.\""
        );

        text.addPara("The words are delivered without threat, without urgency, yet with the kind of certainty that makes refusal feel temporary at best.");

        float totalCredits = Global.getSector().getPlayerFleet().getCargo().getCredits().get();

        text.addPara("You have %s",
            Misc.getBrightPlayerColor(),
            Misc.getDGSCredits(totalCredits)
        );

        options.addOption("Pay tribute to the Cult of the Great Circle (" + Misc.getDGSCredits((float)price) + ")", OptionId.LISTEN);
        options.addOption("Walk away", OptionId.LEAVE);

        // Check if the player has enough credits - disable option to LISTEN if not.
        if (totalCredits < price) {
            options.setEnabled(OptionId.LISTEN, false); // grey it out if can't afford
            options.setTooltip(OptionId.LISTEN, "You don't have enough credits.");
        }
    }

    @Override
    public void optionSelected(String optionText, Object optionData) {
        super.optionSelected(optionText, optionData);
        options.clearOptions(); // reset choices each time

        if (optionData == OptionId.LISTEN) {
            text.addPara("You slide the offering across the table. The cultist gathers it with slow, deliberate motions, as though performing a ritual more than a transaction.");

            text.addPara("From within " + getHisOrHer() + " robe, " + getHeOrShe() + " produces a fragment of weathered paper - an old star map, annotated in looping script. " + getHisOrHer() + " finger traces a path, halting at a system your charts had marked as unremarkable. A point of light is circled, and the cultist whispers: %s",
                Misc.getGrayColor(),
                "\"There. A gate long forgotten. The Circle remembers.\""
            );

            Integer price = getCultistPrice();

            if (addRandomGateIntel(dialog)) {
                Global.getSector().getPlayerFleet().getCargo().getCredits().subtract(price);
                AddRemoveCommodity.addCreditsLossText(price, dialog.getTextPanel());
            }

            this.encounterCompleted = true; // event is totally finished
            this.done = true;               // end the event

        } else if (optionData == OptionId.LEAVE) {

            text.addPara("You step back, shaking your head. The cultist merely inclines " + getHisOrHer() + " own, eyes veiled. %s",
                Misc.getGrayColor(),
                "\"The Circle turns, whether you walk its arc or no. We may yet meet again.\""
            );

            text.addPara("The symbol on the table remains, waiting.");

            this.done = true;               // end the event
        } 
    }



    // ========================================================================
    //      Determining player tribute size
    // ========================================================================
    private Integer getCultistPrice() {
        if (this.cultistPrice == null) {
            this.cultistPrice = generatePrice();
        }
        return this.cultistPrice;
    }

    private Integer generatePrice() {
        MutableCharacterStatsAPI playerStats = Global.getSector().getPlayerPerson().getStats();
        int level = playerStats.getLevel();
        int price = 20000 * level; // scale on player level.

        return price;
    }



    // ========================================================================
    //      Handling unknown gate selecting and intel
    // ========================================================================
    private boolean unknownGateExists() {
        for (SectorEntityToken gate : getAllInactiveGates()) {
            if (!isGateKnownToPlayer(gate))
                return true;
        }
        return false;
    }

    private boolean addRandomGateIntel(InteractionDialogAPI dialog) {
        SectorEntityToken gate = pickRandomUndiscoveredGate(Misc.random);
        if (gate == null) {
            return false;
        }
        GateIntel gateIntel = new GateIntel(gate);
        IntelManagerAPI intelManager = Global.getSector().getIntelManager();

        intelManager.addIntel(gateIntel);
        gateIntel.sendUpdateIfPlayerHasIntel(gateIntel, dialog.getTextPanel());
        
        return true;
    }

    private Integer getTotalGateCount() {
        List<SectorEntityToken> gateList = getAllInactiveGates();
        return gateList.size();
    }

    private Integer getUndiscoveredGateCount() {
        Integer undiscoveredGateCount = 0;
        for (SectorEntityToken gate : getAllInactiveGates()) {
            if (!isGateKnownToPlayer(gate)) {
                undiscoveredGateCount++;
            }
        }

        return undiscoveredGateCount;
    }

    private SectorEntityToken pickRandomUndiscoveredGate(Random rng) {
        List<SectorEntityToken> undiscovered = new ArrayList<>();
        for (SectorEntityToken gate : getAllInactiveGates()) {
            if (!isGateKnownToPlayer(gate)) {
                undiscovered.add(gate);
            }
        }

        if (undiscovered.isEmpty()) {
            return null;
        }

        return undiscovered.get(rng.nextInt(undiscovered.size()));
    }

    private List<SectorEntityToken> getAllInactiveGates() {
        List<SectorEntityToken> gatesList = new ArrayList<>();

        for (StarSystemAPI system : Global.getSector().getStarSystems()) {
            for (SectorEntityToken entity : system.getCustomEntities()) {
                if (Entities.INACTIVE_GATE.equals(entity.getCustomEntityType())) {
                    gatesList.add(entity);
                }
            }
        }

        return gatesList;
    }

    // Get player Gate intels and check if this gate location is already there
    private boolean isGateKnownToPlayer(SectorEntityToken gate) {
        List<IntelInfoPlugin> gateIntelList = Global.getSector().getIntelManager().getIntel(GateIntel.class);

        if (gateIntelList == null)
            return false;

        for (IntelInfoPlugin intelItem : gateIntelList) {
            if (intelItem instanceof GateIntel) {
                GateIntel gateIntelItem = (GateIntel) intelItem;

                SectorEntityToken mapLoc = gateIntelItem.getMapLocation(null);
                if (mapLoc != null && mapLoc.getId() != null && mapLoc.getId().equals(gate.getId())) {
                    return true;
                }
            }
        }

        return false;
    }

    

    // ========================================================================
    //      Cultist Person
    // ========================================================================
    protected String getPersonFaction() {
        return "independent";
    }

    protected String getPersonRank() {
        return Ranks.ELDER;
    }

    protected String getPersonPost() {
        return Ranks.CITIZEN;
    }

    protected String getPersonPortrait() {
        return null;
    }

    protected FullName.Gender getPersonGender() {
        return Gender.ANY;
    }

}
