package dev.semisaint.unusualachievements.legacy112;

import dev.semisaint.unusualachievements.core.*;
import net.minecraft.stats.StatBase;
import net.minecraft.stats.StatList;

import java.util.HashMap;
import java.util.Map;

public final class AchievementDefinitions112 {
	public static final AchievementId PYROMANCERS_HANDSHAKE = new AchievementId("pyromancers_handshake");

	public static final AchievementId CAKE_ADDICT = new AchievementId("cake_addict");
	public static final AchievementId PAPERWORK_DEMON = new AchievementId("paperwork_demon");
	public static final AchievementId BELL_RINGER = new AchievementId("bell_ringer");

	public static final AchievementId NO_REASON = new AchievementId("no_reason");
	public static final AchievementId BAD_FOOD_CRITIC = new AchievementId("bad_food_critic");
	public static final AchievementId HONEST_SLEEP = new AchievementId("honest_sleep");
	public static final AchievementId FALLING_STAR = new AchievementId("falling_star");
	public static final AchievementId NOON_DEAL = new AchievementId("noon_deal");
	public static final AchievementId JUST_BECAUSE = new AchievementId("just_because");
	public static final AchievementId TRUCE = new AchievementId("truce");
	public static final AchievementId INSURANCE_SPEEDRUN = new AchievementId("insurance_speedrun");
	public static final AchievementId FOURTH_WALL = new AchievementId("fourth_wall");
	public static final AchievementId NOTHING_TO_SEE = new AchievementId("nothing_to_see");
	public static final AchievementId SINGLE_QUESTION = new AchievementId("single_question");
	public static final AchievementId POLITE_TO_MONSTERS = new AchievementId("polite_to_monsters");
	public static final AchievementId WRONG_ANIMAL = new AchievementId("wrong_animal");
	public static final AchievementId RAIN_FIRE = new AchievementId("rain_fire");
	public static final AchievementId GOTH_PHASE = new AchievementId("goth_phase");
	public static final AchievementId STATUE = new AchievementId("statue");
	public static final AchievementId NOISE_COMPLAINT = new AchievementId("noise_complaint");
	public static final AchievementId WRONG_TIME = new AchievementId("wrong_time");
	public static final AchievementId WRONG_TARGET = new AchievementId("wrong_target");
	public static final AchievementId GROUNDHOG_DAY = new AchievementId("groundhog_day");

	public static final AchievementId SHULKER_COLLECTOR = new AchievementId("shulker_collector");
	public static final AchievementId STARING_CONTEST = new AchievementId("staring_contest");
	public static final AchievementId CAVALRY_DUEL = new AchievementId("cavalry_duel");
	public static final AchievementId MOOSHROOM_LIGHTNING = new AchievementId("mooshroom_lightning");
	public static final AchievementId LAST_INGOT_GAMBLE = new AchievementId("last_ingot_gamble");
	public static final AchievementId BLIND_MARKSMAN = new AchievementId("blind_marksman");

	public static final AchievementId ANVIL_OF_REGRET = new AchievementId("anvil_of_regret");
	public static final AchievementId FRIENDLY_FIRE_APOLOGY = new AchievementId("friendly_fire_apology");
	public static final AchievementId LIGHTNING_FARMER = new AchievementId("lightning_farmer");
	public static final AchievementId LAST_WORDS = new AchievementId("last_words");
	public static final AchievementId WORLD_BOTTOM = new AchievementId("world_bottom");
	public static final AchievementId BEDTIME_BOMB = new AchievementId("bedtime_bomb");
	public static final AchievementId SLEPT_THROUGH_THE_RAID = new AchievementId("slept_through_the_raid");
	public static final AchievementId OWN_TNT_DEATH = new AchievementId("own_tnt_death");
	public static final AchievementId TRADE_BETRAYAL = new AchievementId("trade_betrayal");
	public static final AchievementId BURIED_ALIVE_ESCAPE = new AchievementId("buried_alive_escape");
	public static final AchievementId BEE_GAUNTLET = new AchievementId("bee_gauntlet");
	public static final AchievementId TRIPLE_KILL = new AchievementId("triple_kill");
	public static final AchievementId SNOWBALL_ASSASSIN = new AchievementId("snowball_assassin");

	public static final AchievementId MINECART_KIDNAPPING = new AchievementId("minecart_kidnapping");
	public static final AchievementId ELYTRA_DENIAL = new AchievementId("elytra_denial");
	public static final AchievementId HAIRS_BREADTH_DUEL = new AchievementId("hairs_breadth_duel");
	public static final AchievementId WARDEN_GHOST = new AchievementId("warden_ghost");
	public static final AchievementId DRAGON_NO_TOTEM = new AchievementId("dragon_no_totem");
	public static final AchievementId NAKED_KING = new AchievementId("naked_king");
	public static final AchievementId RAID_DIPLOMAT = new AchievementId("raid_diplomat");

	private static final Map<String, StatBase> VANILLA_STATS = new HashMap<>();
	static {
		VANILLA_STATS.put("eat_cake_slice", StatList.CAKE_SLICES_EATEN);
		VANILLA_STATS.put("enchant_item", StatList.ITEM_ENCHANTED);
	}

	private static Map<String, LocalizedText> locales(String k1, LocalizedText v1, String k2, LocalizedText v2) {
		Map<String, LocalizedText> m = new HashMap<>();
		m.put(k1, v1);
		m.put(k2, v2);
		return m;
	}

	private AchievementDefinitions112() {}

	public static StatBase vanillaStat(String path) { return VANILLA_STATS.get(path); }

	public static void registerAll() {
		// Flagship
		AchievementRegistry.register(new AchievementDefinition(PYROMANCERS_HANDSHAKE, locales(
			"ru_ru", new LocalizedText("Рукопожатие пиромана",
				"Забей крипера насмерть голыми руками, стоя в лаве во время грозы.",
				"Страховка это не покрывает."),
			"en_us", new LocalizedText("Pyromancer's Handshake",
				"Punch a Creeper to death bare-handed while standing in lava during a thunderstorm.",
				"Your insurance does not cover this.")
		), "unthemed", new CustomEventRule("bare-handed creeper kill while lava-standing during a thunderstorm")));

		// Tier 1
		AchievementRegistry.register(new AchievementDefinition(CAKE_ADDICT, locales(
			"ru_ru", new LocalizedText("Королевство пирожных", "Съешь 50 кусков торта.",
				"Ни одного дня рождения не было. Тебе просто нравится торт."),
			"en_us", new LocalizedText("Cake Kingdom", "Eat 50 slices of cake.",
				"There wasn't a single birthday. You just like cake.")
		), "unthemed", new StatThresholdRule("eat_cake_slice", 50)));

		AchievementRegistry.register(new AchievementDefinition(PAPERWORK_DEMON, locales(
			"ru_ru", new LocalizedText("Бумажный демон", "Зачаруй 25 предметов на столе зачарования.",
				"Библиотекарь давно сменил номер."),
			"en_us", new LocalizedText("Paperwork Demon", "Enchant 25 items at an enchanting table.",
				"The librarian changed their number a while ago.")
		), "unthemed", new StatThresholdRule("enchant_item", 25)));

		// Adapted 1.12.2: Note Block over Gold Block 30 times
		AchievementRegistry.register(new AchievementDefinition(BELL_RINGER, locales(
			"ru_ru", new LocalizedText("Звонарь", "Сыграй 30 раз на нотном блоке, стоящем на золотом блоке.",
				"Жители уже не реагируют. Им всё равно."),
			"en_us", new LocalizedText("Bell Ringer", "Ring a note block placed on top of a gold block 30 times.",
				"The villagers stopped reacting. They just don't care anymore.")
		), "unthemed", new CustomEventRule("ring note block on gold block 30 times")));

		// Tier 1b
		AchievementRegistry.register(new AchievementDefinition(NO_REASON, locales(
			"ru_ru", new LocalizedText("Без особой причины", "Съешь плод хоруса, будучи полностью сытым.",
				"Голод тут ни при чём."),
			"en_us", new LocalizedText("No Particular Reason", "Eat a chorus fruit while completely full.",
				"Hunger has nothing to do with it.")
		), "unthemed", new CustomEventRule("eat chorus fruit at max hunger")));

		AchievementRegistry.register(new AchievementDefinition(BAD_FOOD_CRITIC, locales(
			"ru_ru", new LocalizedText("Плохой критик", "Съешь ядовитую картошку.",
				"В отзыве ты поставишь один балл. Если доживёшь до отзыва."),
			"en_us", new LocalizedText("Bad Food Critic", "Eat a poisonous potato.",
				"One star in the review. If you live to write it.")
		), "unthemed", new CustomEventRule("eat a poisonous potato")));

		AchievementRegistry.register(new AchievementDefinition(HONEST_SLEEP, locales(
			"ru_ru", new LocalizedText("Спал без обмана",
				"Пролежи в кровати до самого утра так, чтобы ночь прошла естественно, без ускорения времени.",
				"Ты единственный, кто сделал это по-настоящему честно."),
			"en_us", new LocalizedText("Honest Sleep",
				"Stay in bed until morning without the usual time-skip kicking in.",
				"You're the only one who actually did it properly.")
		), "unthemed", new CustomEventRule("sleep a full night naturally")));

		AchievementRegistry.register(new AchievementDefinition(FALLING_STAR, locales(
			"ru_ru", new LocalizedText("Падающая звезда", "Убей моба в прыжке, падая с высоты минимум 4 блоков.",
				"Гравитация — тоже оружие. Причём бесплатное."),
			"en_us", new LocalizedText("Falling Star", "Kill a mob mid-air while falling from at least 4 blocks up.",
				"Gravity is a weapon too. And it's free.")
		), "unthemed", new CustomEventRule("kill mob while falling >= 4 blocks")));

		AchievementRegistry.register(new AchievementDefinition(NOON_DEAL, locales(
			"ru_ru", new LocalizedText("Ровно в полдень", "Заверши сделку с жителем точно в игровой полдень.",
				"Житель даже не понял, что стал частью ритуала."),
			"en_us", new LocalizedText("High Noon Deal", "Complete a villager trade at exactly in-game noon.",
				"The villager never realized he was part of a ritual.")
		), "unthemed", new CustomEventRule("villager trade at noon")));

		AchievementRegistry.register(new AchievementDefinition(JUST_BECAUSE, locales(
			"ru_ru", new LocalizedText("Просто так", "Съешь золотое яблоко на полном здоровье, вне боя.",
				"Экономика мира только что тихо заплакала."),
			"en_us", new LocalizedText("Just Because", "Eat a golden apple at full health, outside of combat.",
				"Somewhere, the world's economy just quietly wept.")
		), "unthemed", new CustomEventRule("eat golden apple at full health outside combat")));

		AchievementRegistry.register(new AchievementDefinition(TRUCE, locales(
			"ru_ru", new LocalizedText("Временное перемирие",
				"Простой в 3 блоках от крипера 30 секунд, не спровоцировав взрыв.",
				"Пока что вы оба делаете вид, что всё нормально."),
			"en_us", new LocalizedText("Temporary Truce",
				"Stand within 3 blocks of a creeper for 30 seconds without setting it off.",
				"For now, you're both pretending this is normal.")
		), "unthemed", new CustomEventRule("stand near non-swelling creeper 30s")));

		AchievementRegistry.register(new AchievementDefinition(INSURANCE_SPEEDRUN, locales(
			"ru_ru", new LocalizedText("Скоростная страховка",
				"Установи точку возрождения и умри в течение 10 секунд.",
				"Страховка оформлена и использована в рекордный срок."),
			"en_us", new LocalizedText("Insurance Speedrun",
				"Set your respawn point and die within 10 seconds.",
				"Policy issued and claimed in record time.")
		), "unthemed", new CustomEventRule("die within 10s of bed interaction")));

		AchievementRegistry.register(new AchievementDefinition(FOURTH_WALL, locales(
			"ru_ru", new LocalizedText("Ачивка за ачивки",
				"Открой собственную карточку достижений 10 раз за один заход.",
				"Я честно не думал, что кто-то будет делать это специально."),
			"en_us", new LocalizedText("Achievement For Achievements",
				"Open your own achievement card 10 times in one session.",
				"I honestly didn't think anyone would do this on purpose.")
		), "unthemed", new CustomEventRule("open own card 10 times")));

		AchievementRegistry.register(new AchievementDefinition(NOTHING_TO_SEE, locales(
			"ru_ru", new LocalizedText("Нечего смотреть", "Открой карточку игрока, у которого пока нет ни одного достижения.",
				"Ты заглянул. Там было пусто."),
			"en_us", new LocalizedText("Nothing To See", "Open another player's card while they have zero achievements unlocked.",
				"You looked. It was empty.")
		), "unthemed", new CustomEventRule("open another player's empty card")));

		AchievementRegistry.register(new AchievementDefinition(SINGLE_QUESTION, locales(
			"ru_ru", new LocalizedText("Ёмко", "Напиши в чат сообщение, состоящее ровно из одного символа «?».",
				"Исчерпывающий вопрос. Исчерпывающий ответ так и не пришёл."),
			"en_us", new LocalizedText("Concise", "Send a chat message consisting of exactly one character: \"?\".",
				"A complete question. The complete answer never arrived.")
		), "unthemed", new CustomEventRule("send '?' in chat")));

		AchievementRegistry.register(new AchievementDefinition(POLITE_TO_MONSTERS, locales(
			"ru_ru", new LocalizedText("Вежливость превыше всего",
				"Взаимодействуй (правый клик) с враждебным мобом голой рукой.",
				"Он не оценил жест."),
			"en_us", new LocalizedText("Politeness Above All",
				"Right-click a hostile mob with an empty hand.",
				"He did not appreciate the gesture.")
		), "unthemed", new CustomEventRule("empty-hand right-click hostile mob")));

		AchievementRegistry.register(new AchievementDefinition(WRONG_ANIMAL, locales(
			"ru_ru", new LocalizedText("Не туда постригся",
				"Попробуй постричь ножницами моба, которого нельзя постричь (например, корову).",
				"Шерсти там не было. Ты всё равно попробовал."),
			"en_us", new LocalizedText("Wrong Animal",
				"Try to shear a mob that can't be sheared (a cow, for example).",
				"There was no wool. You tried anyway.")
		), "unthemed", new CustomEventRule("use shears on cow")));

		// Adapted 1.12.2: light Netherrack in rain
		AchievementRegistry.register(new AchievementDefinition(RAIN_FIRE, locales(
			"ru_ru", new LocalizedText("Огонь под дождём",
				"Подожги адский камень (кремнём и сталью) во время дождя.",
				"Физику это не остановило. Тебя тоже."),
			"en_us", new LocalizedText("Fire In The Rain",
				"Light netherrack with flint and steel during rainfall.",
				"Physics didn't stop it. Neither did you.")
		), "unthemed", new CustomEventRule("light netherrack in rain")));

		AchievementRegistry.register(new AchievementDefinition(GOTH_PHASE, locales(
			"ru_ru", new LocalizedText("Готическая фаза",
				"Надень полный комплект кожаной брони, окрашенной в чёрный цвет.",
				"Все проходят через это. Не все документируют."),
			"en_us", new LocalizedText("Goth Phase",
				"Wear a full set of leather armor dyed black.",
				"Everyone goes through it. Not everyone documents it.")
		), "unthemed", new CustomEventRule("equip full black leather armor")));

		AchievementRegistry.register(new AchievementDefinition(STATUE, locales(
			"ru_ru", new LocalizedText("Живая статуя",
				"Не двигайся и не поворачивай камеру 60 секунд подряд ночью.",
				"Рекорд не засчитан только потому, что его никто не мерил."),
			"en_us", new LocalizedText("Living Statue",
				"Don't move or turn the camera for 60 straight seconds at night.",
				"The record doesn't count only because nobody was timing it.")
		), "unthemed", new CustomEventRule("motionless at night 60s")));

		AchievementRegistry.register(new AchievementDefinition(NOISE_COMPLAINT, locales(
			"ru_ru", new LocalizedText("Жалоба соседей", "Сыграй на нотном блоке (правый клик) ночью.",
				"Соседей нет. Жалоба всё равно есть."),
			"en_us", new LocalizedText("Noise Complaint", "Play a note block at night.",
				"There are no neighbors. There's a complaint anyway.")
		), "unthemed", new CustomEventRule("right-click note block at night")));

		AchievementRegistry.register(new AchievementDefinition(WRONG_TIME, locales(
			"ru_ru", new LocalizedText("Не вовремя", "Попробуй лечь спать днём.",
				"Кровать оценила энтузиазм, но не поддержала."),
			"en_us", new LocalizedText("Bad Timing", "Try to go to sleep during the day.",
				"The bed appreciated the enthusiasm. It did not comply.")
		), "unthemed", new CustomEventRule("right-click bed during day")));

		// Adapted 1.12.2: right-click Llama holding Emerald
		AchievementRegistry.register(new AchievementDefinition(WRONG_TARGET, locales(
			"ru_ru", new LocalizedText("Не с тем поговорил",
				"Попробуй поторговаться с ламой, нажав по ней ПКМ с изумрудом в руке.",
				"Лама тоже не поняла, что происходит."),
			"en_us", new LocalizedText("Wrong Contact",
				"Try to trade with a llama by right-clicking it while holding an emerald.",
				"The llama didn't understand what was happening either.")
		), "unthemed", new CustomEventRule("right-click llama holding emerald")));

		AchievementRegistry.register(new AchievementDefinition(GROUNDHOG_DAY, locales(
			"ru_ru", new LocalizedText("День сурка", "Проспи 5 ночей подряд в одной и той же кровати.",
				"Однообразие — тоже стиль жизни."),
			"en_us", new LocalizedText("Groundhog Day", "Sleep 5 nights in a row in the same bed.",
				"Monotony is a lifestyle too.")
		), "unthemed", new CustomEventRule("sleep 5 consecutive nights in same bed")));

		// Tier 2
		AchievementRegistry.register(new AchievementDefinition(SHULKER_COLLECTOR, locales(
			"ru_ru", new LocalizedText("Коллекционер шалкеров",
				"Открой шалкеры пяти разных цветов за одну минуту.",
				"Ты явно готовился к переезду."),
			"en_us", new LocalizedText("Shulker Collector",
				"Open shulker boxes of five different colors within one minute.",
				"You were clearly planning to move.")
		), "unthemed", new CustomEventRule("open 5 distinct shulker colors in 60s")));

		AchievementRegistry.register(new AchievementDefinition(STARING_CONTEST, locales(
			"ru_ru", new LocalizedText("Гляделки",
				"Разозли эндермена, находясь вообще без брони, и продержись рядом 10 секунд без урона.",
				"Он моргнул первым. Наверное."),
			"en_us", new LocalizedText("Staring Contest",
				"Anger an enderman while wearing no armor at all, and last 10 seconds next to it unharmed.",
				"It blinked first. Probably.")
		), "unthemed", new CustomEventRule("survive 10s near angry enderman unarmored")));

		AchievementRegistry.register(new AchievementDefinition(CAVALRY_DUEL, locales(
			"ru_ru", new LocalizedText("Дуэль наездников",
				"Убей жокея (зомби верхом на курице), сам сидя верхом на лошади.",
				"Кавалерия против пехоты. Не совсем честно."),
			"en_us", new LocalizedText("Cavalry Duel",
				"Kill a chicken jockey while riding a horse yourself.",
				"Cavalry versus infantry. Not exactly fair.")
		), "unthemed", new CustomEventRule("kill chicken jockey while riding horse")));

		// Adapted 1.12.2: lightning strikes mooshroom within 8 blocks
		AchievementRegistry.register(new AchievementDefinition(MOOSHROOM_LIGHTNING, locales(
			"ru_ru", new LocalizedText("Грозовая корова",
				"Стой в 8 блоках, когда молния ударит в грибную корову.",
				"Наука бессильна. Молния — нет."),
			"en_us", new LocalizedText("Storm Cow",
				"Stand within 8 blocks when lightning strikes a mooshroom.",
				"Science can't explain it. Lightning can.")
		), "unthemed", new CustomEventRule("stand within 8 blocks when lightning strikes mooshroom")));

		// Adapted 1.12.2: trade last emerald with villager
		AchievementRegistry.register(new AchievementDefinition(LAST_INGOT_GAMBLE, locales(
			"ru_ru", new LocalizedText("Последний изумруд",
				"Обменяй у жителя свой единственный и последний изумруд.",
				"Ты поставил всё на кон ради сомнительной сделки."),
			"en_us", new LocalizedText("Last Emerald Gamble",
				"Trade your one and only emerald with a villager.",
				"You bet everything on a questionable deal.")
		), "unthemed", new CustomEventRule("trade last emerald with villager")));

		AchievementRegistry.register(new AchievementDefinition(BLIND_MARKSMAN, locales(
			"ru_ru", new LocalizedText("Слепой снайпер",
				"Убей моба выстрелом из лука, находясь под эффектом Слепоты.",
				"Ты не видел, куда стрелял. Оно сработало."),
			"en_us", new LocalizedText("Blind Marksman",
				"Kill a mob with a bow shot while under the Blindness effect.",
				"You couldn't see where you were shooting. It worked.")
		), "unthemed", new CustomEventRule("arrow kill while blinded")));

		// Tier 3
		AchievementRegistry.register(new AchievementDefinition(ANVIL_OF_REGRET, locales(
			"ru_ru", new LocalizedText("Наковальня сожалений",
				"Сломай блок под наковальней и погибни от её падения в течение 5 сек.",
				"Физика — точная наука. Ты — не физик."),
			"en_us", new LocalizedText("Anvil of Regret",
				"Break the block under an anvil and die to its fall within 5 seconds.",
				"Physics is an exact science. You are not a physicist.")
		), "unthemed", new CustomEventRule("die to falling anvil within 5s")));

		AchievementRegistry.register(new AchievementDefinition(FRIENDLY_FIRE_APOLOGY, locales(
			"ru_ru", new LocalizedText("Извини за дружественный огонь",
				"Ударь железного голема и погибни от его ответного удара в течение 5 секунд.",
				"Он не умеет прощать. Он умеет бить."),
			"en_us", new LocalizedText("Sorry About the Friendly Fire",
				"Hit an iron golem and die to its retaliation within 5 seconds.",
				"It doesn't know how to forgive. It knows how to hit.")
		), "unthemed", new CustomEventRule("hit iron golem then die to it within 5s")));

		// Adapted 1.12.2: on Gold Block in storm kill Charged Creeper or witness lightning mob kill
		AchievementRegistry.register(new AchievementDefinition(LIGHTNING_FARMER, locales(
			"ru_ru", new LocalizedText("Молния на заказ",
				"Стоя на золотом блоке во время грозы, убей заряженного крипера или стань свидетелем гибели моба от молнии.",
				"Ты нашёл законный способ обзавестись личным богом грома."),
			"en_us", new LocalizedText("Lightning On Demand",
				"Standing on a gold block during a thunderstorm, kill a charged creeper or witness a mob killed by lightning.",
				"You found a legal way to get your own personal thunder god.")
		), "unthemed", new CustomEventRule("on gold block in storm kill charged creeper or witness lightning kill")));

		AchievementRegistry.register(new AchievementDefinition(LAST_WORDS, locales(
			"ru_ru", new LocalizedText("Последнее слово",
				"Напиши в чат сообщение, заканчивающееся словом «прощайте», и умри в течение 30 сек.",
				"Драматично. Ты явно это распланировал."),
			"en_us", new LocalizedText("Last Words",
				"Send a chat message ending in \"farewell\", then die within 30 seconds.",
				"Dramatic. You clearly planned this.")
		), "unthemed", new CustomEventRule("die within 30s of farewell chat")));

		// Adapted 1.12.2: Y <= 4 solo
		AchievementRegistry.register(new AchievementDefinition(WORLD_BOTTOM, locales(
			"ru_ru", new LocalizedText("Дно мира",
				"Сломай любой блок на глубине Y ≤ 4 в Верхнем мире, будучи единственным игроком на сервере.",
				"Здесь тебя никто не услышит. И это радует."),
			"en_us", new LocalizedText("Bottom Of The World",
				"Break any block at Y ≤ 4 in the Overworld while you're the only player on the server.",
				"No one can hear you down here. That's a comfort.")
		), "unthemed", new CustomEventRule("break block at Y<=4 in overworld solo")));

		AchievementRegistry.register(new AchievementDefinition(BEDTIME_BOMB, locales(
			"ru_ru", new LocalizedText("Отбой в аду",
				"Попробуй лечь спать в Нижнем мире или Энде и выживи во взрыве кровати.",
				"Кровать не одобрила локацию. И сказала об этом громко."),
			"en_us", new LocalizedText("Lights Out, Down Under",
				"Try to sleep in the Nether or the End and survive the bed's explosion.",
				"The bed did not approve of the location. It said so loudly.")
		), "unthemed", new CustomEventRule("survive bed explosion outside overworld")));

		// Adapted 1.12.2: sleep with illagers or >=3 hostile mobs within 24 blocks
		AchievementRegistry.register(new AchievementDefinition(SLEPT_THROUGH_THE_RAID, locales(
			"ru_ru", new LocalizedText("Проспал нашествие",
				"Проспи до утра, пока в 24 блоках от кровати бродят обитатели особняка или не менее 3 враждебных мобов.",
				"Они так и не поняли, куда ты делся."),
			"en_us", new LocalizedText("Slept Through The Siege",
				"Sleep through to morning while illagers or at least 3 hostile mobs are within 24 blocks of your bed.",
				"They never did figure out where you went.")
		), "unthemed", new CustomEventRule("sleep with illagers or >=3 hostile mobs within 24 blocks")));

		AchievementRegistry.register(new AchievementDefinition(OWN_TNT_DEATH, locales(
			"ru_ru", new LocalizedText("Сам себе сапёр",
				"Подожги TNT и погибни от его взрыва в течение нескольких секунд.",
				"Инструкция по безопасности лежала рядом. Ты даже не открывал её..."),
			"en_us", new LocalizedText("Self-Taught Demolitionist",
				"Light TNT and die to its blast within a few seconds.",
				"The safety instructions were right there. You didn't even open them...")
		), "unthemed", new CustomEventRule("ignite TNT then die to blast within 5s")));

		AchievementRegistry.register(new AchievementDefinition(TRADE_BETRAYAL, locales(
			"ru_ru", new LocalizedText("Клятвопреступник",
				"Убей жителя в течение 5 секунд после сделки с ним.",
				"Гарантийный талон он выписать не успел."),
			"en_us", new LocalizedText("Oathbreaker",
				"Kill a villager within 5 seconds of trading with him.",
				"He didn't even get to write out the warranty.")
		), "unthemed", new CustomEventRule("kill villager within 5s of trading")));

		AchievementRegistry.register(new AchievementDefinition(BURIED_ALIVE_ESCAPE, locales(
			"ru_ru", new LocalizedText("Похоронен заживо (почти)",
				"Получи урон от удушения в блоке и останься в живых с менее чем 2 сердцами здоровья.",
				"Клаустрофобия — это теперь личное."),
			"en_us", new LocalizedText("Buried Alive (Almost)",
				"Take suffocation damage from being stuck in a block and survive with less than 2 hearts.",
				"Claustrophobia just got personal.")
		), "unthemed", new CustomEventRule("survive suffocation below 2 hearts")));

		// Adapted 1.12.2: 3 distinct Cave Spiders in 5s no helmet
		AchievementRegistry.register(new AchievementDefinition(BEE_GAUNTLET, locales(
			"ru_ru", new LocalizedText("Паучий гнев",
				"Получи урон от трёх разных пещерных пауков в течение 5 секунд, не имея шлема на голове.",
				"Шахта запомнила твоё лицо. В прямом смысле."),
			"en_us", new LocalizedText("Spider Gauntlet",
				"Take damage from three different cave spiders within 5 seconds while wearing no helmet.",
				"The mineshaft remembers your face. Literally.")
		), "unthemed", new CustomEventRule("3 distinct cave spiders within 5s no helmet")));

		AchievementRegistry.register(new AchievementDefinition(TRIPLE_KILL, locales(
			"ru_ru", new LocalizedText("Тройное попадание",
				"Убей трёх мобов за 10 секунд, каждый раз — новым видом оружия.",
				"Статистика говорит — это либо мастерство, либо паника."),
			"en_us", new LocalizedText("Triple Threat",
				"Kill three mobs within 10 seconds, using a different weapon type each time.",
				"Statistically, this is either skill or panic.")
		), "unthemed", new CustomEventRule("3 kills with 3 distinct weapons within 10s")));

		AchievementRegistry.register(new AchievementDefinition(SNOWBALL_ASSASSIN, locales(
			"ru_ru", new LocalizedText("Снежный убийца",
				"Столкни моба снежком в пропасть так, чтобы он погиб от падения.",
				"Технически ты его не бил. Технически он мёртв."),
			"en_us", new LocalizedText("Snowball Assassin",
				"Knock a mob off a ledge with a snowball so it dies from the fall.",
				"Technically you didn't hit it. Technically it's dead.")
		), "unthemed", new CustomEventRule("mob dies from fall within 3s of snowball hit")));

		// Tier 4
		AchievementRegistry.register(new AchievementDefinition(MINECART_KIDNAPPING, locales(
			"ru_ru", new LocalizedText("Вагонетка-похититель",
				"Прокати жителя в вагонетке без остановки минимум минуту.",
				"Согласия у него никто не спрашивал. Едет молча — а что ему остаётся?)"),
			"en_us", new LocalizedText("Minecart Kidnapping",
				"Cart a villager around non-stop for at least a minute.",
				"Nobody asked for his consent. He's riding quietly - what else can he do?")
		), "unthemed", new CustomEventRule("moving minecart with villager near player 60s")));

		AchievementRegistry.register(new AchievementDefinition(ELYTRA_DENIAL, locales(
			"ru_ru", new LocalizedText("Свобода отменяется",
				"Раскрой элитру и разбейся о землю в течение 2 сек после старта полёта.",
				"Полёт и посадка — почти одновременно. Рекорд, которым не гордятся."),
			"en_us", new LocalizedText("Freedom Denied",
				"Deploy an elytra and crash into the ground within 2 seconds of takeoff.",
				"Takeoff and landing, almost simultaneous. Not a record you brag about.")
		), "unthemed", new CustomEventRule("fall death within 2s of elytra takeoff")));

		AchievementRegistry.register(new AchievementDefinition(HAIRS_BREADTH_DUEL, locales(
			"ru_ru", new LocalizedText("Дуэль на волоске",
				"Убей другого игрока, если у вас обоих было пол-сердца в момент удара (нужен второй игрок).",
				"Что-ж, тебе повезло чуть больше."),
			"en_us", new LocalizedText("Hair's Breadth Duel",
				"Kill another player when you both had half a heart of health at the moment of the blow.",
				"Well, you got slightly luckier.")
		), "unthemed", new CustomEventRule("PvP kill both at half heart")));

		// Adapted 1.12.2: Elder Guardian no-hit
		AchievementRegistry.register(new AchievementDefinition(WARDEN_GHOST, locales(
			"ru_ru", new LocalizedText("Тише, чем тишина",
				"Нанеси смертельный удар Древнему стражу, ни разу не получив от него урон за всю встречу.",
				"Его лазер так и не коснулся тебя. Вот это мастерство — или удача."),
			"en_us", new LocalizedText("Quieter Than Silence",
				"Deal the killing blow to an Elder Guardian without ever taking damage from it during the whole encounter.",
				"Its laser never even touched you. That's skill - or luck.")
		), "unthemed", new CustomEventRule("kill Elder Guardian without taking damage from it")));

		AchievementRegistry.register(new AchievementDefinition(DRAGON_NO_TOTEM, locales(
			"ru_ru", new LocalizedText("На честном слове",
				"Нанеси добивающий удар Дракону Края, имея пол-сердца здоровья и ни одного Тотема Бессмертия в инвентаре.",
				"Статистика была против тебя. Ты не слушал статистику."),
			"en_us", new LocalizedText("On A Wing And A Prayer",
				"Land the finishing blow on the Ender Dragon with half a heart of health and no Totem of Undying in your inventory.",
				"The odds were against you. You don't listen to odds.")
		), "unthemed", new CustomEventRule("kill Ender Dragon at half heart no totem")));

		AchievementRegistry.register(new AchievementDefinition(NAKED_KING, locales(
			"ru_ru", new LocalizedText("Голый король",
				"Убей Иссушителя, не имея на себе ни одного предмета брони.",
				"Броня — это костыль для слабых. Или просто здравый смысл, которым ты пренебрёг."),
			"en_us", new LocalizedText("The Naked King",
				"Kill the Wither while wearing no armor at all.",
				"Armor is a crutch for the weak. Or just common sense, which you ignored.")
		), "unthemed", new CustomEventRule("kill Wither unarmored")));

		// Adapted 1.12.2: kill Evoker or 3 Illagers in 60s without taking damage
		AchievementRegistry.register(new AchievementDefinition(RAID_DIPLOMAT, locales(
			"ru_ru", new LocalizedText("Дипломатическая неприкосновенность",
				"Убей призывателя или 3 обитателей особняка за 60 секунд, не получив ни единицы урона.",
				"Они не посмели. Или не заметили."),
			"en_us", new LocalizedText("Diplomatic Immunity",
				"Kill an Evoker or 3 illagers within 60 seconds without taking a single point of damage.",
				"They didn't dare. Or they didn't notice.")
		), "unthemed", new CustomEventRule("kill evoker or 3 illagers in 60s without damage")));
	}
}
