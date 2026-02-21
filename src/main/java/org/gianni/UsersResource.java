package org.gianni;

import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.gianni.entity.QuarkusUser;
import org.gianni.repository.QuarkusUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@Path("/users")
public class UsersResource {

    private static final Logger LOGGER = LoggerFactory.getLogger(UsersResource.class);

    private static final String INFO_LOG = """
                %s, %s - GET %s - Thread : %s
                """;

    private static final String START = "[START]";
    private static final String END = "[END]";

    @Inject
    QuarkusUserRepository quarkusUserRepository;

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public List<QuarkusUser> getUsers() {
        return QuarkusUser.listAll();
    }

    @GET
    @Path("/{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public QuarkusUser getById(@PathParam("id") UUID id) throws InterruptedException {
        UUID uuid = UUID.randomUUID();

        formattedLog(START, uuid, "/{id}");

        QuarkusUser user = quarkusUserRepository.blockingFindById(id);
        if(user == null) {
            throw new NotFoundException("No user found for id:" + id);
        }

        user.transactionUUID = uuid;

        formattedLog(END, uuid, "/{id}");
        return user;
    }

    @GET
    @Path("/non-blocking/{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Uni<QuarkusUser> getByIdNonBlocking(@PathParam("id") UUID id) {
        UUID uuid = UUID.randomUUID();
        formattedLog(START, uuid, "/non-blocking/{id}");

        return quarkusUserRepository.nonBlockingFindById(id)
                .onItem().ifNull().failWith(() -> new NotFoundException("No user found for id:" + id))
                .call(quarkusUser -> {
                    quarkusUser.transactionUUID = uuid;
                    return Uni.createFrom().item(quarkusUser);
                })
                .onItem().invoke(() -> formattedLog(END, uuid, "/non-blocking/{id}"));
    }

    @GET
    @Path("/non-blocking-optimized/{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Uni<QuarkusUser> getByIdReactiveOptimized(@PathParam("id") UUID id) {
        UUID uuid = UUID.randomUUID();
        formattedLog(START, uuid, "/non-blocking-optimized/{id}");

        return quarkusUserRepository.nonBlockingOptimizedFindById(id)
                .onItem().ifNull().failWith(() -> new NotFoundException("No user found for id:" + id))
                .onItem().invoke(user -> {
                    user.transactionUUID = uuid;
                    formattedLog(END, uuid, "/non-blocking-optimized/{id}");
                });
    }

    @POST
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Produces(MediaType.APPLICATION_JSON)
    @Transactional
    public Response createUser(
            @FormParam("name") String name,
            @FormParam("age") int age
    ) {
        LOGGER.info(String.format("POST /users: name: %s, age: %s", name, age));

        QuarkusUser createdUser = new QuarkusUser();
        createdUser.name = name;
        createdUser.age = age;
        quarkusUserRepository.persist(createdUser);

        LOGGER.info("User:" + createdUser);

        return Response.created(URI.create("/users/" + createdUser.id)).entity(createdUser).build();
    }

    private void formattedLog(String type, UUID uuid, String endpoint) {
        LOGGER.info(String.format(INFO_LOG, type, uuid, endpoint, Thread.currentThread().getName()));
    }
}
