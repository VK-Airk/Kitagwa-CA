package com.nucleus.client;

import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.nucleus.NucleusMod;
import com.nucleus.client.JackpotAnimation.DropType;
/**
 * Rare-drop detection copied from SkyHanni:
 * <ul>
 * <li>{@code CrystalNucleusApi.kt} — Divan's Alloy, Quick Claw and Jade Dye
 * all drop from the Crystal Nucleus bundle, whose loot is announced in chat
 * as a {@code CRYSTAL NUCLEUS LOOT BUNDLE} block listing each item on its
 * own 4-space-indented line, closed by a {@code ▬} divider. That is how the
 * drops are known before pickup — there is no RARE DROP line for them. Every
 * indented loot line is therefore item-checked for all three drops.
 * Jaderalds, Divan Fragments, Gemstone Mixtures and Flawless gemstones
 * use the same configurable 1-in-N animation chance.</li>
 * <li>{@code RareDropMessages.kt} + loot trackers — kept only as a backup
 * net: if Hypixel ever announces one of our items via {@code RARE DROP!},
 * {@code CRAZY RARE DROP!}, {@code VERY RARE DROP!} etc., that fires too.</li>
 * </ul>
 */
public final class JackpotDetector {
	private static boolean inBundleLoop = false;
	private static long bundleLoopStart = 0L;
	private static final long BUNDLE_LOOP_TIMEOUT_MS = 30_000L;
	/** Jaderalds seen in the current bundle block (for Double Trouble). */
	private static int bundleJaderalds = 0;
	/** Every loot line of the latest bundle block (for the MAXWIN total). */
	private static final java.util.List<String> BUNDLE_LINES = new java.util.ArrayList<>();
	private static long bundleLinesAt = 0L;

	private JackpotDetector() {
	}

	/**
	 * The latest bundle's loot lines if it opened within {@code maxAgeMs},
	 * else an empty list. Main thread (chat and the wheel run there).
	 */
	public static java.util.List<String> recentBundleLines(long maxAgeMs) {
		if (bundleLinesAt == 0L || System.currentTimeMillis() - bundleLinesAt > maxAgeMs) {
			return java.util.List.of();
		}
		return new java.util.ArrayList<>(BUNDLE_LINES);
	}

	static long bundleForReward(long started){
        return started>=bundleLinesAt && started-bundleLinesAt<5000 ? bundleLinesAt : 0;
    }

    private static boolean forcePending,forcedBundle;
    private static DropType featured;
    private static String[] featuredGem;
    private static long lastLootAt;

    static void tickForced(){
        if(forcePending && !BUNDLE_LINES.isEmpty() && System.currentTimeMillis()-lastLootAt>1500)finishForced();
    }
    private static void finishForced(){
        if(!forcePending)return;
        forcePending=false;
        if(BUNDLE_LINES.isEmpty() || !NucleusMod.CONFIG.kcaEnabled || !NucleusMod.CONFIG.jackpotEnabled)return;
        if(featured==DropType.FLAWLESS_GEMSTONE && featuredGem!=null)JackpotAnimation.setFlawless(featuredGem[0],featuredGem[1]);
        JackpotAnimation.startBundle(featured==null?DropType.BUNDLE:featured);
    }
    public static int animationOdds(DropType drop){
        var cfg=NucleusMod.CONFIG;
        return switch(drop){
            case JADERALD -> cfg.jackpotOddsJaderald;
            case DIVAN_FRAGMENT -> cfg.jackpotOddsFragment;
            case GEMSTONE_MIXTURE -> cfg.jackpotOddsMixture;
            case FLAWLESS_GEMSTONE -> cfg.jackpotOddsFlawless;
            default -> cfg.rareAnimationOdds.getOrDefault(drop.name(),1);
        };
    }
    public static void setAnimationOdds(DropType drop,int n){
        var cfg=NucleusMod.CONFIG;
        switch(drop){
            case JADERALD -> cfg.jackpotOddsJaderald=n;
            case DIVAN_FRAGMENT -> cfg.jackpotOddsFragment=n;
            case GEMSTONE_MIXTURE -> cfg.jackpotOddsMixture=n;
            case FLAWLESS_GEMSTONE -> cfg.jackpotOddsFlawless=n;
            default -> {if(n==1)cfg.rareAnimationOdds.remove(drop.name());else cfg.rareAnimationOdds.put(drop.name(),n);}
        }
    }
    private static void offer(DropType drop,String[] gem){
        if(forcedBundle){
            if(!forcePending)return;
            if(featured==null || priority(drop)>priority(featured)){featured=drop;featuredGem=gem;}
        }else if(rollOdds(animationOdds(drop))){
            // Never let a later fragment replace a better reel reward from the same bundle.
            if(featured!=null && JackpotAnimation.hasSlots() && priority(featured)>=priority(drop))return;
            featured=drop;
            if(gem!=null)JackpotAnimation.setFlawless(gem[0],gem[1]);
            JackpotAnimation.start(drop);
        }
    }
    private static int priority(DropType drop){
        return switch(drop){
            case DIVANS_ALLOY -> 8; case JADE_DYE -> 7; case QUICK_CLAW -> 6; case PRECIOUS_PEARL -> 5;
            case FLAWLESS_GEMSTONE -> 4; case JADERALD -> 3; case GEMSTONE_MIXTURE -> 2; default -> 1;
        };
    }
    static java.util.List<String> lootForVault(long bundle){
        return bundle!=0 && bundle==bundleLinesAt ? java.util.List.copyOf(BUNDLE_LINES) : java.util.List.of();
    }

    public static void reset() {
        NucleusMod.SPEEDRUN.briefcase.leave();
        forcedBundle=false;forcePending=false;featured=null;featuredGem=null;
        bundleLinesAt=0;
        BUNDLE_LINES.clear();
		inBundleLoop = false;
		bundleLoopStart = 0L;
		bundleJaderalds = 0;
		Achievements.resetBundle();
	}

	public static DropType matchAnnouncement(String colorlessNorm) {
		// "rare drop!" covers "crazy rare drop!" and "very rare drop!".
		boolean announcement = colorlessNorm.contains("rare drop!")
			|| colorlessNorm.contains("pet drop!")
			|| (colorlessNorm.contains("pray") && colorlessNorm.contains("rngesus"));
		if (!announcement) {
			return null;
		}
		return matchItem(colorlessNorm);
	}

	public static DropType matchItem(String colorlessNorm) {
		if (colorlessNorm.contains("divans alloy")) {
			return DropType.DIVANS_ALLOY;
		}
		if (colorlessNorm.contains("jade dye")) {
			return DropType.JADE_DYE;
		}
		if (colorlessNorm.contains("quick claw")) {
			return DropType.QUICK_CLAW;
		}
		// ~1 in 610 per bundle roll (rarer than a Claw): always spins.
		if (colorlessNorm.contains("precious pearl")) {
			return DropType.PRECIOUS_PEARL;
		}
		return null;
	}

	/** Reward achievement item on a line (also covers fragment/jaderald). */
	public static String matchRewardItem(String colorlessNorm) {
		if (colorlessNorm.contains("divan fragment")) {
			return "fragment";
		}
		if (colorlessNorm.contains("jaderald")) {
			return "jaderald";
		}
		if (colorlessNorm.contains("quick claw")) {
			return "claw";
		}
		if (colorlessNorm.contains("divans alloy")) {
			return "alloy";
		}
		if (colorlessNorm.contains("jade dye")) {
			return "jade";
		}
		return null;
	}

	private static String norm(String raw) {
		return HollowsDetector.stripFormatting(raw)
			.toLowerCase()
			.replace("'", "")
			.replace("’", "");
	}

	public static void onGameMessage(String raw) {
		if(raw!=null && raw.indexOf('\n')>=0){for(String line:raw.split("\\R"))onGameMessage(line);return;}
		if (raw == null) {
			return;
		}
		// The jackpot plays anywhere: bundle chat looks the same in every
		// lobby, and this is the one feature allowed outside the Hollows.
		// getString() already strips colors but keeps spaces/indent and symbols.
		String colorless = HollowsDetector.stripFormatting(raw).toLowerCase();
		String trimmed = colorless.trim();
        if (NucleusMod.CONFIG.rarePartyAlert && SkyBlockDetector.isOnSkyBlock())
            NucleusPartyAlerts.drop(NucleusPartyAlerts.personalDrop(HollowsDetector.stripFormatting(raw)));

		// Bundle block start: "  CRYSTAL NUCLEUS LOOT BUNDLE" (tracked for
		// SkyHanni parity; matching below does not depend on it).
		if (trimmed.startsWith("crystal nucleus loot bundle")) {
            if (System.currentTimeMillis()-bundleLinesAt<2000) return;
            finishForced();
            if(SkyBlockDetector.isOnSkyBlock()){
                var store=NucleusMod.SPEEDRUN;
                boolean toolsChanged=ToolSets.completedBundle();
                boolean streakChanged=store.briefcase.nextBundle();
                // General saves the streak with the bundle achievement update.
                if(toolsChanged || (streakChanged && !dev.purplepad.KcaEdition.GENERAL))store.save();
            }else NucleusMod.SPEEDRUN.briefcase.leave();
            forcedBundle=forcePending=(NucleusMod.CONFIG.everyBundle || NucleusMod.CONFIG.rewardReveal == com.nucleus.NucleusConfig.Reveal.Uncover) && NucleusMod.CONFIG.jackpotEnabled;
            featured=null;featuredGem=null;
			Achievements.closeBundle();
			Achievements.openBundle();
			inBundleLoop = true;
			bundleLoopStart = System.currentTimeMillis();
			bundleJaderalds = 0;
			BUNDLE_LINES.clear();
			bundleLinesAt = bundleLoopStart;
			// Run history keeps the latest bundle only: a new block wipes
			// whatever the previous one collected.
			SpeedrunManager.noteBundleBlockStart();
			return;
		}
		if (inBundleLoop) {
			if (System.currentTimeMillis() - bundleLoopStart > BUNDLE_LOOP_TIMEOUT_MS) {
				inBundleLoop = false;
				bundleJaderalds = 0;
				Achievements.closeBundle();
			} else if (isDividerLine(trimmed)) {
                finishForced();
				inBundleLoop = false;
				bundleJaderalds = 0;
				Achievements.closeBundle();
				SpeedrunManager.noteBundleClosed();
				return;
			}
		}

		// Own-loot lines (4-space indent) prove obtains no matter the
		// toggles: the Recall Potion's indented bundle line is the obtain
		// event, exactly like Jaderald and the other bundle loot below.
		// Player chat can never be 4-space indented (name comes first),
		// and this is double-checked below like every other detector.
		String recallNorm = norm(raw);
		if (raw.startsWith("    ") && !ChatLines.isPlayerChat(recallNorm)
			&& recallNorm.contains("recall potion")) {
			Achievements.unlockFun("terraria");
		}

		// Streak sightings (b2b achievements): framed bundle lines only, so
		// player chat can never stuff them. Animation toggle aside on purpose.
		if (raw.startsWith("    ") && inBundleLoop
			&& System.currentTimeMillis() - bundleLoopStart <= BUNDLE_LOOP_TIMEOUT_MS) {
			lastLootAt=System.currentTimeMillis();
			String item = norm(raw);
            Achievements.recordBundleItem(item);
            if (NucleusMod.CONFIG.rarePartyAlert && !ChatLines.isPlayerChat(item)) {
                DropType rare = matchItem(item);
                if (rare != null) NucleusPartyAlerts.drop(rare.displayName);
            }
			if (BUNDLE_LINES.size() < 64) {
				BUNDLE_LINES.add(HollowsDetector.stripFormatting(raw).trim());
			}
			// Run history: every framed loot line, verbatim (amounts included).
			// Recorded even with the wheel switched off.
			SpeedrunManager.noteBundleLoot(HollowsDetector.stripFormatting(raw).trim());
		}

		if (!NucleusMod.CONFIG.jackpotEnabled) {
			return;
		}

		// Every drop is detected like the Alloy: the Crystal Nucleus loot
		// bundle lists items on their own 4-space-indented lines. Wheel
		// spins AND their achievements ONLY come from inside that block
		// (other loot sources — vanguard keys, corpses, bosses — indent
		// too but must never fire them).
		if (raw.startsWith("    ")) {
			String n = norm(raw);
			if (!inBundleLoop) {
				return;
			}
            DropType t=matchItem(n);
            if(t!=null)offer(t,null);
            else if(n.contains("jaderald"))offer(DropType.JADERALD,null);
            else if(n.contains("divan fragment") || n.contains("divans fragment"))offer(DropType.DIVAN_FRAGMENT,null);
            else if(n.contains("gemstone mixture"))offer(DropType.GEMSTONE_MIXTURE,null);
            else if(n.contains("flawless"))offer(DropType.FLAWLESS_GEMSTONE,flawlessParts(n));
			String g = matchRewardItem(n);
			if (g != null) {
				Achievements.onRewardDrop(g);
			}
			if (n.contains("jaderald")) {
				// Stacked loot prints once with an amount ("2x Jaderald"
				// or "Jaderald x2") — count amounts, not lines.
				bundleJaderalds += lootAmount(n);
				if (bundleJaderalds >= 2) {
					Achievements.unlockFun("double");
				}
			}
			if (n.contains("divans alloy")) {
				Achievements.onOwnAlloy(System.currentTimeMillis());
			}
			return;
		}

		// Non-indented lines: only announcement-backed drops count. A player
		// typing "I got a quick claw!" — or even "RARE DROP! quick claw" —
		// in chat must never fire the animation or the reward achievements.
		String n = norm(raw);
		if (ChatLines.isPlayerChat(n)) {
			return;
		}
		if (matchAnnouncement(n) == null) {
			return;
		}
		DropType t = matchItem(n);
		if (t != null && rollOdds(animationOdds(t))) {
			JackpotAnimation.start(t);
		}
		String g = matchRewardItem(n);
		if (g != null) {
			Achievements.onRewardDrop(g);
		}
		if (n.contains("divans alloy")) {
			Achievements.onAlloyAnnouncement(System.currentTimeMillis());
		}
	}

	private static final Pattern LEADING_AMOUNT = Pattern.compile("^(\\d+)\\s*x\\b");
	private static final Pattern TRAILING_AMOUNT = Pattern.compile("\\bx\\s*(\\d+)$");
	private static final Pattern FLAWLESS_GEM = Pattern.compile("flawless ([a-z]+)");

	/** 1-in-N roll from a config odds value (clamped sane). */
	private static boolean rollOdds(int oneInN) {
		int n = Math.min(1000000, Math.max(1, oneInN));
		return n==1 || ThreadLocalRandom.current().nextInt(n)==0;
	}

	/** "flawless ruby x2" -> {"Flawless Ruby", "ruby"} for totem + model id. */
	private static String[] flawlessParts(String colorlessNorm) {
		Matcher m = FLAWLESS_GEM.matcher(colorlessNorm);
		if (m.find()) {
			String gem = m.group(1);
			if (!gem.isBlank() && !gem.equals("gemstone")) {
				return new String[] {
					"Flawless " + Character.toUpperCase(gem.charAt(0)) + gem.substring(1), gem };
			}
		}
		return new String[] { "Flawless Gemstone", "ruby" };
	}

	/** Stack size on a bundle loot line ("2x Jaderald" or "Jaderald x2", else 1). */
	private static int lootAmount(String colorlessNorm) {
		Matcher m = LEADING_AMOUNT.matcher(colorlessNorm);
		if (m.find()) {
			try {
				return Math.max(1, Integer.parseInt(m.group(1)));
			} catch (NumberFormatException ignored) {
			}
		}
		m = TRAILING_AMOUNT.matcher(colorlessNorm);
		if (m.find()) {
			try {
				return Math.max(1, Integer.parseInt(m.group(1)));
			} catch (NumberFormatException ignored) {
			}
		}
		return 1;
	}

	private static boolean isDividerLine(String trimmed) {		if (trimmed.length() < 32) {
			return false;
		}
		for (int i = 0; i < trimmed.length(); i++) {
			if (trimmed.charAt(i) != '▬') {
				return false;
			}
		}
		return true;
	}
}
