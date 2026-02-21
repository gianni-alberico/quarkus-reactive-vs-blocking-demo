package org.gianni.repository;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.infrastructure.Infrastructure;
import jakarta.enterprise.context.ApplicationScoped;
import org.gianni.entity.QuarkusUser;

import java.time.Duration;
import java.util.UUID;

@ApplicationScoped
public class QuarkusUserRepository implements PanacheRepositoryBase<QuarkusUser, UUID> {

    /**
     * Modèle Impératif Pur (Thread-per-request)
     * Bloque le thread d'exécution actuel (Worker Thread)
     * * Impact : Si le pool de threads est saturé, les nouvelles requêtes sont mises en file d'attente
     */
    public QuarkusUser blockingFindById(UUID uuid) throws InterruptedException {
        Thread.sleep(5000);
        return QuarkusUser.findById(uuid);
    }

    /**
     * Modèle Réactif avec délégation
     * Libère l'I/O Thread immédiatement en déléguant la tâche bloquante
     * au pool de threads Worker
     * * Impact : L'application reste réactive (peut répondre à d'autres requêtes),
     * mais le débit final reste limité par la taille du Worker Pool
     */
    public Uni<QuarkusUser> nonBlockingFindById(UUID uuid) {
        return Uni.createFrom().item(() -> {
            try {
                Thread.sleep(5000);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            return (QuarkusUser) QuarkusUser.findById(uuid);
        }).runSubscriptionOn(Infrastructure.getDefaultWorkerPool());
    }

    /**
     * Modèle Réactif Optimal (Simulé)
     * Le travail "utile" est délégué au worker pool mais se termine vite
     * Le délai est géré de façon non-bloquante par l'Event Loop
     * * Impact : Scalabilité maximale
     * Les threads workers sont libérés presque instantanément
     */
    public Uni<QuarkusUser> nonBlockingOptimizedFindById(UUID uuid) {
        return Uni.createFrom().item(() -> (QuarkusUser) QuarkusUser.findById(uuid))
                .runSubscriptionOn(Infrastructure.getDefaultWorkerPool())
                .onItem().delayIt().by(Duration.ofSeconds(5));
    }
}
