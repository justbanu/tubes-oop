package nangor.core;

final class ChaseStrategy implements MovementStrategy {
    private final MovementStrategy patrol = new PatrolStrategy();
    @Override public Position next(NormalEnemy enemy, GameEngine game) {
        Position target = game.nearestPlayer(enemy.position).position;
        enemy.chasing = enemy.position.distance(target) <= 3;
        return enemy.chasing
                ? game.pathStep(enemy.position, target, p -> game.enemyCanEnter(p, enemy))
                : patrol.next(enemy, game);
    }
}
