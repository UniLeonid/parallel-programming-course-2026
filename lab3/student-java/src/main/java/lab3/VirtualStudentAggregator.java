package lab3;

import org.jspecify.annotations.NullMarked;

import java.util.concurrent.Executors;

@NullMarked
public class VirtualStudentAggregator extends StudentAggregator {

    public VirtualStudentAggregator(Kit kit) {
        super(kit, Executors.newVirtualThreadPerTaskExecutor());
    }
}
