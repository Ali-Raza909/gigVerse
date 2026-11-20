package gigverse.bl.repository;

import java.util.function.Supplier;

public interface UnitOfWork {

    <T> T transactional(Supplier<T> work);

    default void transactional(Runnable work) {
        transactional(() -> {
            work.run();
            return null;
        });
    }
}
