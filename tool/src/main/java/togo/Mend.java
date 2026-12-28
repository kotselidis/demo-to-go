package togo;

import java.util.List;
import org.teavm.model.ClassHolder;
import org.teavm.model.ClassHolderTransformer;
import org.teavm.model.ClassHolderTransformerContext;
import org.teavm.model.Instruction;
import org.teavm.model.MethodReference;
import org.teavm.model.ValueType;
import org.teavm.model.Variable;
import org.teavm.model.instructions.BinaryInstruction;
import org.teavm.model.instructions.CastNumberInstruction;
import org.teavm.model.instructions.InvocationType;
import org.teavm.model.instructions.InvokeInstruction;
import org.teavm.model.instructions.NumericOperandType;

/** Works on every class that TeaVM compiles, the JDK's too. */
public final class Mend implements ClassHolderTransformer {

    /** Through these the JDK reaches into the JVM. TeaVM would let them return null, and that would show only on the page. */
    private static final String SECRETS = "jdk.internal.access.SharedSecrets";

    @Override
    public void transformClass(ClassHolder holder, ClassHolderTransformerContext context) {
        if (holder.getName().equals(SECRETS)) {
            List.copyOf(holder.getMethods()).forEach(holder::removeMethod);
        }
        if (holder.getName().equals("togo.web.Js")) {
            return;
        }
        for (var method : holder.getMethods()) {
            if (method.getProgram() == null) {
                continue;
            }
            for (var block : method.getProgram().getBasicBlocks()) {
                for (var i : block) {
                    if (i instanceof BinaryInstruction b) {
                        boolean isFloat = b.getOperandType() == NumericOperandType.FLOAT;
                        switch (b.getOperation()) {
                            case MODULO -> {
                                if (isFloat || b.getOperandType() == NumericOperandType.DOUBLE) {
                                    rest(b);
                                }
                            }
                            case ADD, SUBTRACT, MULTIPLY, DIVIDE -> {
                                if (isFloat && b.getReceiver() != null) {
                                    var exact = method.getProgram().createVariable();
                                    var to = b.getReceiver();
                                    b.setReceiver(exact);
                                    round(b, exact, to);
                                }
                            }
                            default -> { }
                        }
                    } else if (i instanceof CastNumberInstruction c && c.getTargetType() == NumericOperandType.FLOAT && c.getSourceType() != NumericOperandType.FLOAT && c.getReceiver() != null) {
                        var exact = method.getProgram().createVariable();
                        var to = c.getReceiver();
                        c.setReceiver(exact);
                        round(c, exact, to);
                    }
                }
            }
        }
    }

    /** JavaScript calculates with double. Java's float is rounded after each step, and so are the numbers of the graphics card. */
    private static void round(Instruction after, Variable exact, Variable to) {
        var call = new InvokeInstruction();
        call.setType(InvocationType.SPECIAL);
        call.setMethod(new MethodReference("togo.web.Js", "round", ValueType.FLOAT, ValueType.FLOAT));
        call.setArguments(exact);
        call.setReceiver(to);
        call.setLocation(after.getLocation());
        after.insertNext(call);
    }

    /** TeaVM writes a % (b * c) without the parentheses, which is another number. */
    private static void rest(BinaryInstruction b) {
        var type = b.getOperandType() == NumericOperandType.FLOAT ? ValueType.FLOAT : ValueType.DOUBLE;
        var call = new InvokeInstruction();
        call.setType(InvocationType.SPECIAL);
        call.setMethod(new MethodReference("togo.web.Js", "rest", type, type, type));
        call.setArguments(b.getFirstOperand(), b.getSecondOperand());
        call.setReceiver(b.getReceiver());
        call.setLocation(b.getLocation());
        b.replace(call);
    }
}
