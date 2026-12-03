package nangor.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;

/** Single writer of the world. Input and rendering use commands and immutable snapshots. */
public final class GameEngine {
    static final long LIMIT = 300_000, STEP_NANOS = 10_000_000;
    final MapDefinition definition;
    final RandomGenerator random;
    private final NanoClock clock;
    private final Thread owner = Thread.currentThread();
    private long lastNanos, pendingNanos, nextId;
    long now;
    GameState state = GameState.MENU;
    Player player;
    final List<Player> players = new ArrayList<>();
    private boolean cooperative, kickEnabled;
    Draco boss;
    final EntityStore<Enemy> enemies = new EntityStore<>();
    final EntityStore<Bomb> bombs = new EntityStore<>();
    final EntityStore<Explosion> explosions = new EntityStore<>();
    final Map<Position, Block> blocks = new LinkedHashMap<>();
    final Map<Position, PowerUpType> powerUps = new LinkedHashMap<>();
    int score;
    String message = "Selamat datang di Green Garden.";

    public GameEngine(MapDefinition definition, RandomGenerator random, NanoClock clock) {
        this.definition = java.util.Objects.requireNonNull(definition);
        this.random = java.util.Objects.requireNonNull(random);
        this.clock = java.util.Objects.requireNonNull(clock);
        lastNanos = clock.nanoTime();
    }

    public void configure(boolean cooperative, boolean kickEnabled) {
        assertOwner();
        if (state != GameState.MENU) throw new IllegalStateException("Pilih mode dari menu");
        this.cooperative = cooperative; this.kickEnabled = kickEnabled;
    }

    void forPlayer(int index, GameCommand command) {
        assertOwner();
        if (state != GameState.PLAYING || index >= players.size()) return;
        Player actor = players.get(index);
        if (actor.lives <= 0) return;
        if (command instanceof GameCommand.Move move) move(actor, move.direction());
        else if (command instanceof GameCommand.Select select) select(actor, select.type());
        else if (command == GameCommand.Action.PLACE) place(actor);
        else if (command == GameCommand.Action.DETONATE) detonateRemote(actor);
        else if (command == GameCommand.Action.SHIELD && now >= actor.nextShield) {
            actor.shieldUntil = now + 2000; actor.nextShield = now + 12000;
            message = "Perisai aktif 2 detik; cooldown 12 detik.";
        }
    }

    private void detonateRemote(Player actor) {
        List<Bomb> remote = bombs.all().stream().filter(b -> b.armed && b.type == BombType.REMOTE && b.owner == actor.id).toList();
        if (remote.isEmpty()) message = "Tidak ada Remote Bomb aktif.";
        else detonate(remote);
    }

    private void assertOwner() {
        if (Thread.currentThread() != owner) throw new IllegalStateException("State game hanya boleh diakses thread pemilik");
    }

    public void accept(GameCommand command) {
        assertOwner(); java.util.Objects.requireNonNull(command).execute(this);
        if (state == GameState.PLAYING) { applyDamage(); checkEnd(); }
    }

    public void pulse() {
        assertOwner();
        long current = clock.nanoTime(), delta = current - lastNanos;
        if (delta < 0) throw new IllegalStateException("Clock harus monotonic");
        lastNanos = current;
        if (state != GameState.PLAYING) return;
        pendingNanos += delta;
        while (pendingNanos >= STEP_NANOS && state == GameState.PLAYING) {
            pendingNanos -= STEP_NANOS; now += 10;
            tick();
        }
    }

    void action(GameCommand.Action action) {
        assertOwner();
        switch (action) {
            case EXIT -> state = GameState.EXIT;
            case START -> { if (state == GameState.MENU) reset(); else invalid(); }
            case HELP -> { if (state == GameState.MENU) state = GameState.HELP; else invalid(); }
            case BACK -> {
                if (state != GameState.PLAYING) { state = GameState.MENU; message = "Pilih 1, 2, atau 3."; }
                else invalid();
            }
            case PAUSE -> {
                if (state == GameState.PLAYING) { state = GameState.PAUSED; message = "Permainan dijeda."; }
                else if (state == GameState.PAUSED) { state = GameState.PLAYING; lastNanos = clock.nanoTime(); message = "Permainan dilanjutkan."; }
                else invalid();
            }
            case RESTART -> {
                if (state == GameState.PAUSED || state == GameState.WIN || state == GameState.LOSE) reset();
                else invalid();
            }
            case PLACE, DETONATE, SHIELD -> forPlayer(0, action);
            case INVALID -> invalid();
        }
    }

    private void invalid() { message = "Input tidak valid untuk menu ini."; }

    private void reset() {
        now = 0; pendingNanos = 0; lastNanos = clock.nanoTime(); nextId = 1; score = 0;
        bombs.clear(); explosions.clear(); enemies.clear(); blocks.clear(); powerUps.clear();
        player = new Player(nextId++, definition.spawn);
        players.clear(); players.add(player);
        for (int y = 0; y < MapDefinition.HEIGHT; y++) for (int x = 0; x < MapDefinition.WIDTH; x++) {
            Block block = switch (definition.rows.get(y).charAt(x)) {
                case '#' -> Block.INDESTRUCTIBLE; case 'D' -> Block.DESTRUCTIBLE; case 'R' -> Block.REINFORCED; default -> null;
            };
            if (block != null) blocks.put(new Position(x, y), block);
        }
        for (MapDefinition.EnemySpec spec : definition.enemies) enemies.add(new NormalEnemy(nextId++, spec));
        boss = new Draco(nextId++, definition.bossSpawn); enemies.add(boss);
        powerUps.put(definition.remote, PowerUpType.REMOTE);
        powerUps.putAll(definition.powerUps);
        if (cooperative) players.add(new Player(nextId++, respawn(player, true)));
        state = GameState.PLAYING; message = "Kalahkan 5 enemy dan Draco, lalu masuk X.";
    }

    void move(Direction direction) {
        move(player, direction);
    }

    private void move(Player player, Direction direction) {
        assertOwner();
        if (state != GameState.PLAYING || player.lives <= 0 || now < player.nextMove) return;
        player.direction = direction;
        Position next = player.position.step(direction);
        if (!walkable(next) || playerAt(next) != null) return;
        Bomb obstacle = bombAt(next);
        if (obstacle != null) {
            if (!kickEnabled || !bombCanEnter(next.step(direction))) return;
            obstacle.sliding = direction; obstacle.nextSlide = now + 100;
            player.nextMove = now + player.moveInterval();
            message = "Bomb ditendang!"; return;
        }
        if (enemyAt(next) != null) { hurtPlayer(player); return; }
        player.nextMove = now + player.moveInterval(); player.position = next;
        PowerUpType power = powerUps.remove(next);
        if (power != null) { player.collect(power); message = "Power-up: " + power; }
    }

    void select(BombType type) {
        select(player, type);
    }

    private void select(Player player, BombType type) {
        assertOwner();
        if (state != GameState.PLAYING || player.lives <= 0) return;
        if (type == BombType.REMOTE && !player.remoteUnlocked) { message = "Ambil r untuk membuka Remote Bomb."; return; }
        player.selected = type; message = "Bomb terpilih: " + type;
    }

    private long occupied(Player player) { return bombs.all().stream().filter(b -> b.owner == player.id).count(); }

    private void place(Player player) {
        if (occupied(player) >= player.bombCapacity) { message = "Kapasitas bomb penuh."; return; }
        if (!walkable(player.position) || bombAt(player.position) != null || enemyAt(player.position) != null) {
            message = "Tile tidak dapat ditempati bomb."; return;
        }
        Bomb bomb = player.selected.create(nextId++, player, now); bombs.add(bomb);
        message = "Memasang " + player.selected + ". Segera menjauh!";
        // A bomb placed in an existing flame chains immediately, including Remote Bombs.
        if (explosions.all().stream().anyMatch(e -> e.tiles.contains(bomb.position))) detonate(List.of(bomb));
    }

    private void tick() {
        explosions.removeIf(e -> now >= e.endAt);
        bombs.removeIf(b -> !b.armed && now >= b.releaseAt);
        detonate(bombs.all().stream().filter(b -> b.armed && b.due(now)).toList());
        for (Bomb bomb : bombs.all()) {
            if (!bomb.armed || bomb.sliding == null || now < bomb.nextSlide) continue;
            Position next = bomb.position.step(bomb.sliding);
            if (!bombCanEnter(next)) bomb.sliding = null;
            else {
                bomb.position = next; bomb.nextSlide = now + 100;
                if (explosions.all().stream().anyMatch(e -> e.tiles.contains(next))) detonate(List.of(bomb));
            }
        }
        applyDamage();
        if (players.stream().noneMatch(p -> p.lives > 0)) { checkEnd(); return; }
        for (Enemy enemy : enemies.all()) {
            enemy.update(this);
            if (players.stream().noneMatch(p -> p.lives > 0)) break;
        }
        applyDamage(); checkEnd();
    }

    void detonate(List<Bomb> triggers) {
        ArrayDeque<Bomb> queue = new ArrayDeque<>(triggers);
        Set<Long> queued = new HashSet<>(); for (Bomb b : triggers) queued.add(b.id);
        while (!queue.isEmpty()) {
            Bomb bomb = queue.remove();
            if (!bomb.armed) continue;
            bomb.armed = false; bomb.releaseAt = now + 500;
            Set<Position> area = new LinkedHashSet<>(); area.add(bomb.position);
            for (Direction direction : Direction.values()) {
                Position p = bomb.position;
                for (int i = 0; i < bomb.range; i++) {
                    p = p.step(direction);
                    if (!MapDefinition.inside(p)) break;
                    Block block = blocks.get(p);
                    if (block != null) {
                        if (block.destroyedBy(bomb.type)) {
                            blocks.remove(p);
                            if (block == Block.DESTRUCTIBLE && random.nextDouble() < 0.30) {
                                PowerUpType[] types = PowerUpType.values(); powerUps.put(p, types[random.nextInt(types.length)]);
                            }
                        }
                        break; // A destroyed block's tile is excluded from this activation.
                    }
                    area.add(p);
                }
            }
            Explosion explosion = new Explosion(nextId++, bomb, area, now); explosions.add(explosion);
            for (Bomb other : bombs.all()) if (other.armed && area.contains(other.position) && queued.add(other.id)) queue.add(other);
        }
    }

    private void applyDamage() {
        for (Explosion explosion : explosions.all()) {
            if (now >= explosion.endAt) continue;
            for (Player actor : players)
                if (explosion.tiles.contains(actor.position) && !explosion.damaged.contains(actor.id) && hurtPlayer(actor))
                    explosion.damaged.add(actor.id);
            for (Enemy enemy : enemies.all()) {
                if (!enemy.alive() || !explosion.tiles.contains(enemy.position) || explosion.damaged.contains(enemy.id)) continue;
                if (enemy instanceof Draco draco && !draco.vulnerable(now)) continue;
                explosion.damaged.add(enemy.id); enemy.health = Math.max(0, enemy.health - explosion.type.damage);
                if (!enemy.alive()) { score += enemy.scoreValue; message = enemy instanceof Draco ? "Draco dikalahkan!" : "Enemy dikalahkan! +100"; }
            }
        }
        if (boss.alive() && boss.stage == Draco.Stage.ACTIVE && boss.pattern != AttackPattern.SWOOP)
            for (Player actor : players) if (boss.area.contains(actor.position)) boss.hit(this, actor);
    }

    boolean hurtPlayer() {
        return hurtPlayer(player);
    }

    boolean hurtPlayer(Player player) {
        if (player.lives <= 0 || player.invulnerable(now)) return false;
        player.lives--; message = "Deeper terkena serangan. Nyawa: " + player.lives;
        if (player.lives > 0) {
            player.invulnerableUntil = now + 1500;
            player.position = respawn(player, false); player.nextMove = now;
        }
        return true;
    }

    private Position respawn(Player actor, boolean initial) {
        ArrayDeque<Position> queue = new ArrayDeque<>(); Set<Position> visited = new HashSet<>();
        queue.add(definition.spawn); visited.add(definition.spawn);
        while (!queue.isEmpty()) {
            Position p = queue.remove();
            if (walkable(p) && bombAt(p) == null && enemyAt(p) == null
                    && players.stream().noneMatch(other -> other != actor && other.lives > 0 && other.position.equals(p))
                    && (!initial || (!p.equals(actor.position) && !powerUps.containsKey(p) && !p.equals(definition.exit)))) return p;
            for (Direction d : Direction.values()) {
                Position next = p.step(d);
                if (walkable(next) && visited.add(next)) queue.add(next);
            }
        }
        if (initial) throw new IllegalArgumentException("Map co-op memerlukan tile kosong terhubung untuk spawn pemain kedua");
        throw new IllegalStateException("Tidak tersedia tile respawn");
    }

    private void checkEnd() {
        if (state != GameState.PLAYING) return;
        if (players.stream().noneMatch(p -> p.lives > 0) || now >= LIMIT) { state = GameState.LOSE; message = now >= LIMIT ? "Waktu habis." : "Nyawa habis."; }
        else if (players.stream().anyMatch(p -> p.lives > 0 && p.position.equals(definition.exit)) && enemies.all().stream().noneMatch(Enemy::alive)) {
            score += players.stream().mapToInt(p -> p.lives).sum() * 100 + secondsLeft() * 10;
            state = GameState.WIN; message = "Green Garden berhasil diselamatkan!";
        }
    }

    int secondsLeft() { return (int) Math.max(0, (LIMIT - now) / 1000); }
    boolean walkable(Position p) { return MapDefinition.inside(p) && !blocks.containsKey(p); }
    Player playerAt(Position position) { return players.stream().filter(p -> p.lives > 0 && p.position.equals(position)).findFirst().orElse(null); }
    Player nearestPlayer(Position position) {
        return players.stream().filter(p -> p.lives > 0)
                .min(java.util.Comparator.comparingInt(p -> p.position.distance(position))).orElse(player);
    }
    private boolean bombCanEnter(Position p) { return walkable(p) && bombAt(p) == null && enemyAt(p) == null && playerAt(p) == null; }
    Bomb bombAt(Position p) { return bombs.all().stream().filter(b -> b.armed && b.position.equals(p)).findFirst().orElse(null); }
    Enemy enemyAt(Position p) { return enemies.all().stream().filter(e -> e.alive() && e.position.equals(p)).findFirst().orElse(null); }
    boolean enemyCanEnter(Position p, Enemy self) {
        Enemy other = enemyAt(p);
        return walkable(p) && bombAt(p) == null && (other == null || other == self);
    }
    boolean bossCanEnter(Position p) {
        Enemy other = enemyAt(p);
        return definition.arena.contains(p) && walkable(p) && bombAt(p) == null && (other == null || other == boss);
    }

    Position pathStep(Position start, Position target, Predicate<Position> passable) {
        if (start.equals(target)) return start;
        ArrayDeque<Position> queue = new ArrayDeque<>(); Map<Position, Position> previous = new HashMap<>();
        queue.add(start); previous.put(start, start);
        while (!queue.isEmpty()) {
            Position p = queue.remove();
            for (Direction d : Direction.values()) {
                Position next = p.step(d);
                if (previous.containsKey(next) || !passable.test(next)) continue;
                previous.put(next, p);
                if (next.equals(target)) {
                    while (!previous.get(next).equals(start)) next = previous.get(next);
                    return next;
                }
                queue.add(next);
            }
        }
        return start;
    }

    public GameState state() { assertOwner(); return state; }
    public boolean cooperative() { assertOwner(); return cooperative; }

    public GameSnapshot snapshot() {
        assertOwner();
        if (player == null) return new GameSnapshot(state, List.of(), null, List.of(), List.of(), Set.of(), Set.of(), Set.of(),
                0, 0, 300, message, "WAITING", null, 1, false, List.of(), List.of());
        char[][] grid = new char[MapDefinition.HEIGHT][MapDefinition.WIDTH];
        for (char[] row : grid) java.util.Arrays.fill(row, '.');
        blocks.forEach((p, b) -> grid[p.y()][p.x()] = b.symbol);
        grid[definition.exit.y()][definition.exit.x()] = 'X';
        powerUps.forEach((p, power) -> grid[p.y()][p.x()] = power.symbol);
        List<String> terrain = new ArrayList<>(); for (char[] row : grid) terrain.add(new String(row));
        Set<Position> flames = new HashSet<>(); for (Explosion e : explosions.all()) flames.addAll(e.tiles);
        Set<Position> warning = boss.alive() && boss.stage == Draco.Stage.WARNING ? boss.area : Set.of();
        Set<Position> attack = boss.alive() && boss.stage == Draco.Stage.ACTIVE ? boss.area : Set.of();
        warning.forEach(p -> grid[p.y()][p.x()] = '!'); attack.forEach(p -> grid[p.y()][p.x()] = '^');
        flames.forEach(p -> grid[p.y()][p.x()] = '*');
        for (Bomb b : bombs.all()) if (b.armed) grid[b.position.y()][b.position.x()] = b.type.symbol;
        List<GameSnapshot.EnemyView> enemyViews = new ArrayList<>();
        for (Enemy enemy : enemies.all()) if (enemy.alive()) {
            grid[enemy.position.y()][enemy.position.x()] = enemy instanceof Draco ? 'B' : 'E';
            enemyViews.add(new GameSnapshot.EnemyView(enemy.id, enemy.position, enemy.health,
                    enemy instanceof Draco ? "DRACO" : "NORMAL", enemy instanceof NormalEnemy n && n.chasing ? "CHASE" : "PATROL"));
        }
        for (int i = 0; i < players.size(); i++) {
            Player actor = players.get(i);
            if (actor.lives > 0) grid[actor.position.y()][actor.position.x()] = i == 0 ? (actor.invulnerable(now) ? 'p' : 'P') : '2';
        }
        List<String> board = new ArrayList<>(); for (char[] row : grid) board.add(new String(row));
        return new GameSnapshot(state, board, view(player),
                enemyViews, bombs.all().stream().map(b -> new GameSnapshot.BombView(b.position, b.type, b.range, b.armed, b.id, b.sliding != null)).toList(),
                flames, warning, attack, score, now, secondsLeft(), message, boss.alive() ? boss.stage.name() : "DEFEATED", boss.pattern, boss.phase(), boss.vulnerable(now),
                players.stream().map(this::view).toList(), terrain);
    }

    private GameSnapshot.PlayerView view(Player actor) {
        return new GameSnapshot.PlayerView(actor.position, actor.lives, actor.bombCapacity, (int) occupied(actor),
                actor.blastRange, 1 + 0.5 * actor.speedLevel, actor.selected, actor.remoteUnlocked, actor.invulnerable(now),
                Math.max(0, actor.nextShield - now));
    }
}
