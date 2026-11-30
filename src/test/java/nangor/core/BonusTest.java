package nangor.core;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import nangor.gui.MapDraft;
import nangor.runtime.KeyBindings;
import static nangor.core.TestSupport.*;

public final class BonusTest {
    private BonusTest() { }
    private static Rig bonus(boolean coop, boolean kick) throws Exception {
        Rig rig = new Rig(); rig.game.configure(coop, kick); rig.start(); rig.isolate(); return rig;
    }
    private static void second(Rig rig, GameCommand command) { rig.command(new GameCommand.ForPlayer(1, command)); }

    public static void main(String[] args) throws Exception {
        kick(); kickObstacles(); coop(); cooperativeDamage(); cooperativeEnemies(); shield(); maps(); input();
        System.out.println("BonusTest: PASS kick/fuse/chain/collision, co-op ownership/damage/AI/win/loss, shield/pause, map undo/validation/save/load, input");
    }
    private static void kick() throws Exception {
        Rig r = bonus(false, true); GameEngine g = r.game;
        g.blocks.remove(new Position(4, 1));
        r.command(GameCommand.Action.PLACE); Bomb bomb = g.bombs.all().get(0);
        r.move(Direction.RIGHT); r.advance(300); r.move(Direction.RIGHT);
        r.advance(300); bomb.position = new Position(2, 1); r.move(Direction.LEFT);
        equal(bomb.sliding, Direction.LEFT, "kick direction");
        equal(g.player.position, new Position(3, 1), "kick does not move player into bomb");
        r.advance(100); equal(bomb.position, new Position(1, 1), "bomb slides one tile per 100ms");
        r.advance(100); check(bomb.sliding == null, "wall stops bomb");
        r.advance(2190); check(bomb.armed, "original fuse retained before 3s");
        r.advance(10); check(!bomb.armed, "original fuse expires at 3s");
        equal(g.explosions.all().get(0).position, new Position(1, 1), "explosion at final position");

        Rig p = bonus(false, true); p.game.player.remoteUnlocked = true;
        p.command(new GameCommand.Select(BombType.REMOTE)); p.command(GameCommand.Action.PLACE);
        Bomb remote = p.game.bombs.all().get(0); remote.sliding = Direction.RIGHT; remote.nextSlide = 100;
        p.game.player.position = new Position(1, 2);
        p.advance(200); equal(remote.position, new Position(3, 1), "remote slides");
        p.advance(5000); check(remote.armed, "remote has no fuse after kick");
        p.command(GameCommand.Action.DETONATE); check(!remote.armed, "remote still detonates manually");

        Rig chain = bonus(false, true); GameEngine cg = chain.game;
        cg.player.remoteUnlocked = true; chain.command(new GameCommand.Select(BombType.REMOTE));
        chain.command(GameCommand.Action.PLACE); Bomb moving = cg.bombs.all().get(0);
        Bomb source = new NormalBomb(900, cg.player, 0); source.position = new Position(3, 1); cg.bombs.add(source);
        cg.detonate(List.of(source)); moving.sliding = Direction.RIGHT; moving.nextSlide = 100;
        cg.player.position = new Position(1, 2); chain.advance(100);
        check(!moving.armed, "sliding bomb chains immediately on entering existing flame");
        equal(cg.explosions.size(), 2, "one explosion per chained bomb");
    }
    private static void kickObstacles() throws Exception {
        Rig r = bonus(true, true); GameEngine g = r.game;
        r.command(GameCommand.Action.PLACE); Bomb b = g.bombs.all().get(0);
        g.player.position = new Position(1, 2); b.sliding = Direction.RIGHT; b.nextSlide = 100;
        g.players.get(1).position = new Position(2, 1);
        r.advance(100); equal(b.position, new Position(1, 1), "second player blocks sliding bomb");
        check(b.sliding == null, "bomb stops at second player");
        g.players.get(1).position = new Position(3, 1);
        Bomb other = new NormalBomb(800, g.player, g.now); other.position = new Position(2, 1); g.bombs.add(other);
        b.sliding = Direction.RIGHT; b.nextSlide = g.now + 100; r.advance(100);
        equal(b.position, new Position(1, 1), "other bomb blocks slide");
        g.bombs.removeIf(item -> item == other);
        NormalEnemy enemy = (NormalEnemy) g.enemies.all().get(0); enemy.health = 1;
        enemy.position = new Position(2, 1); enemy.nextMove = Long.MAX_VALUE;
        b.sliding = Direction.RIGHT; b.nextSlide = g.now + 100; r.advance(100);
        equal(b.position, new Position(1, 1), "enemy blocks slide");
        enemy.health = 0; g.blocks.put(new Position(2, 1), Block.REINFORCED);
        b.sliding = Direction.RIGHT; b.nextSlide = g.now + 100; r.advance(100);
        equal(b.position, new Position(1, 1), "block stops slide");
        g.blocks.remove(new Position(2, 1)); b.sliding = Direction.RIGHT; b.nextSlide = g.now + 100;
        r.command(GameCommand.Action.PAUSE); r.advance(1000);
        equal(b.position, new Position(1, 1), "pause freezes slide");
        r.command(GameCommand.Action.PAUSE); r.advance(100);
        equal(b.position, new Position(2, 1), "resume slide");
    }
    private static void coop() throws Exception {
        Rig r = bonus(true, false); GameEngine g = r.game; Player p2 = g.players.get(1);
        equal(g.players.size(), 2, "two players"); check(!g.player.position.equals(p2.position), "distinct safe spawns");
        check(!p2.position.equals(g.definition.remote), "spawn avoids remote pickup");
        p2.position = new Position(3, 1);
        r.command(GameCommand.Action.PLACE); second(r, GameCommand.Action.PLACE);
        equal(g.bombs.size(), 2, "independent capacities");
        second(r, GameCommand.Action.PLACE); equal(g.bombs.size(), 2, "own capacity enforced");
        r.move(Direction.RIGHT); check(g.player.remoteUnlocked && !p2.remoteUnlocked, "pickup only affects taker");
        second(r, new GameCommand.Move(Direction.LEFT)); equal(p2.position, new Position(3, 1), "players cannot overlap");
        g.bombs.clear(); g.player.remoteUnlocked = true; p2.remoteUnlocked = true;
        r.command(new GameCommand.Select(BombType.REMOTE)); second(r, new GameCommand.Select(BombType.REMOTE));
        r.command(GameCommand.Action.PLACE); second(r, GameCommand.Action.PLACE);
        Bomb first = g.bombs.all().get(0), second = g.bombs.all().get(1);
        // Keep the owners' bombs out of chain range to check remote ownership alone.
        second.position = new Position(11, 1);
        second(r, GameCommand.Action.DETONATE); check(first.armed && !second.armed, "remote detonation only own bombs");
        var snapshot = g.snapshot(); equal(snapshot.players().get(0).occupiedSlots(), 1, "P1 slots");
        equal(snapshot.players().get(1).occupiedSlots(), 1, "P2 slot retained during explosion");
        try { snapshot.players().clear(); throw new AssertionError("mutable players snapshot"); }
        catch (UnsupportedOperationException expected) { }
        r.command(GameCommand.Action.PAUSE); r.command(GameCommand.Action.RESTART);
        equal(g.players.size(), 2, "restart retains mode"); check(g.bombs.size() == 0, "restart clears bombs");
        equal(g.players.get(1).lives, 3, "restart resets second player");
    }
    private static void cooperativeDamage() throws Exception {
        Rig r = bonus(true, false); GameEngine g = r.game; Player p2 = g.players.get(1);
        g.player.position = new Position(2, 1); p2.position = new Position(3, 1);
        Bomb bomb = new PumpedBomb(700, g.player, 0); g.bombs.add(bomb); g.detonate(List.of(bomb));
        r.advance(10); equal(g.player.lives, 2, "explosion hurts owner"); equal(p2.lives, 2, "explosion hurts teammate");
        check(!g.player.position.equals(p2.position), "respawns distinct");
        g.player.lives = 0; g.player.invulnerableUntil = 0;
        Position dead = g.player.position; r.move(Direction.RIGHT); equal(g.player.position, dead, "dead player cannot move");
        r.command(GameCommand.Action.PLACE); equal(g.bombs.size(), 1, "dead player cannot plant");
        r.advance(500); equal(g.state, GameState.PLAYING, "one survivor keeps game running");
        p2.position = g.definition.exit; r.advance(10); equal(g.state, GameState.WIN, "survivor can win");
        equal(g.score, 3190, "shared score includes surviving lives and time");
        Rig loss = bonus(true, false); loss.game.player.lives = 0; loss.game.players.get(1).lives = 0;
        loss.advance(10); equal(loss.game.state, GameState.LOSE, "both dead loses");
        Rig timeout = bonus(true, false); timeout.advance(300000); equal(timeout.game.state, GameState.LOSE, "shared timer loses");
    }
    private static void cooperativeEnemies() throws Exception {
        Rig r = bonus(true, false); GameEngine g = r.game;
        NormalEnemy enemy = (NormalEnemy) g.enemies.all().get(0); enemy.health = 1; enemy.position = new Position(9, 3);
        Player p2 = g.players.get(1); p2.position = new Position(8, 3);
        r.advance(700); equal(p2.lives, 2, "chase attacks second player"); equal(g.player.lives, 3, "primary unaffected");
        g.player.lives = 0; p2.position = new Position(9, 7); g.boss.health = 8;
        r.advance(10); equal(g.boss.stage, Draco.Stage.WARNING, "second player activates boss");
        equal(g.boss.target, p2.position, "boss targets living second player");
        g.boss.stage = Draco.Stage.ACTIVE; g.boss.pattern = AttackPattern.WING_GUST;
        g.boss.area = java.util.Set.of(p2.position); p2.invulnerableUntil = 0;
        r.command(new GameCommand.ForPlayer(1, new GameCommand.Select(BombType.NORMAL)));
        equal(p2.lives, 1, "boss hurts second player");

        for (AttackPattern pattern : new AttackPattern[]{AttackPattern.FIRE_BREATH, AttackPattern.BITE, AttackPattern.WING_GUST}) {
            Rig area = bonus(true, false); GameEngine ag = area.game;
            ag.boss.health = 8; ag.boss.stage = Draco.Stage.ACTIVE; ag.boss.pattern = pattern;
            ag.boss.area = java.util.Set.of(ag.player.position, ag.players.get(1).position);
            area.command(new GameCommand.Select(BombType.NORMAL));
            equal(ag.player.lives, 2, pattern + " hits P1"); equal(ag.players.get(1).lives, 2, pattern + " hits P2");
            equal(ag.boss.hitPlayers.size(), 2, "boss tracks damage per player");
        }
        Rig swoop = bonus(true, false); GameEngine sg = swoop.game;
        sg.player.position = new Position(10, 7); sg.players.get(1).position = new Position(11, 7);
        sg.boss.health = 8; sg.boss.position = new Position(9, 7); sg.boss.stage = Draco.Stage.ACTIVE;
        sg.boss.pattern = AttackPattern.SWOOP; sg.boss.swoopPath = List.of(new Position(10, 7), new Position(11, 7));
        sg.boss.activeStart = 0; sg.boss.activeDuration = 1000; sg.boss.transitionAt = 1000;
        swoop.advance(1000); equal(sg.player.lives, 2, "swoop hits P1"); equal(sg.players.get(1).lives, 2, "swoop hits P2");
    }
    private static void shield() throws Exception {
        Rig r = bonus(true, false); GameEngine g = r.game;
        second(r, GameCommand.Action.SHIELD); Player p2 = g.players.get(1);
        check(p2.invulnerable(g.now) && !g.player.invulnerable(g.now), "shield is personal");
        check(!g.hurtPlayer(p2), "shield blocks damage");
        r.advance(1990); check(p2.invulnerable(g.now), "shield before boundary");
        r.command(GameCommand.Action.PAUSE); r.advance(5000); check(p2.invulnerable(g.now), "pause freezes shield");
        r.command(GameCommand.Action.PAUSE); r.advance(10); check(!p2.invulnerable(g.now), "shield expires at 2s");
        second(r, GameCommand.Action.SHIELD); check(!p2.invulnerable(g.now), "cooldown prevents reactivation");
        r.advance(10000); second(r, GameCommand.Action.SHIELD); check(p2.invulnerable(g.now), "shield ready at 12s");
    }
    private static void maps() throws Exception {
        MapDefinition original = MapDefinition.load(Path.of("config")); MapDraft draft = new MapDraft(original);
        List<String> before = draft.rows(); draft.paint(3, 1, 'h'); equal(draft.rows().get(1).charAt(3), 'h', "paint item");
        draft.undo(); equal(draft.rows(), before, "memento restores rows");
        draft.paint(3, 1, 'h'); MapDefinition custom = draft.validate();
        equal(custom.powerUps.get(new Position(3, 1)), PowerUpType.HEART, "custom pickup preserved");
        Path dir = Files.createTempDirectory("nangor-map-test-"); Path file = dir.resolve("garden.map");
        try {
            draft.save(file); MapDraft loaded = MapDraft.load(file); equal(loaded.rows(), draft.rows(), "save/load roundtrip");
            Rig rig = new Rig(); GameEngine game = new GameEngine(loaded.validate(), new java.util.Random(17), rig.clock);
            game.accept(GameCommand.Action.START); check(game.powerUps.containsKey(new Position(3, 1)), "engine loads custom items");
            String saved = Files.readString(file); draft.paint(1, 1, '.');
            try { draft.save(file); throw new AssertionError("invalid map saved"); } catch (MapValidationException expected) { }
            equal(Files.readString(file), saved, "invalid map does not overwrite file");
            draft.undo(); draft.paint(2, 1, '.');
            try { draft.validate(); throw new AssertionError("map without remote accepted"); } catch (MapValidationException expected) { }
            draft.undo(); draft.paint(3, 1, '#'); draft.paint(1, 2, '#');
            try { draft.validate(); throw new AssertionError("unreachable map accepted"); } catch (MapValidationException expected) { }
            try { draft.paint(0, 1, '.'); throw new AssertionError("border editable"); } catch (IllegalArgumentException expected) { }
            Files.writeString(file, "x".repeat(4097));
            try { MapDraft.load(file); throw new AssertionError("oversize map accepted"); } catch (java.io.IOException expected) { }
        } finally { Files.deleteIfExists(file); Files.deleteIfExists(dir); }
    }
    private static void input() {
        equal(KeyBindings.decode(KeyBindings.UP, GameState.PLAYING, true),
                new GameCommand.ForPlayer(1, new GameCommand.Move(Direction.UP)), "co-op arrows");
        equal(KeyBindings.decode('w', GameState.PLAYING, true), new GameCommand.Move(Direction.UP), "P1 WASD");
        equal(KeyBindings.decode('v', GameState.PLAYING), GameCommand.Action.SHIELD, "CLI shield");
        try { new GameCommand.ForPlayer(1, GameCommand.Action.RESTART); throw new AssertionError("global action in player wrapper"); }
        catch (IllegalArgumentException expected) { }
    }
}
