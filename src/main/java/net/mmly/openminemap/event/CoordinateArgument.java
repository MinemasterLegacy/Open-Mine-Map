package net.mmly.openminemap.event;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.arguments.SerializableArgument;
import org.jspecify.annotations.NonNull;

class CoordinateValue {
    public String value;

    CoordinateValue(String s) {
        value = s;
    }

    public static CoordinateValue fromString(String s) {
        return new CoordinateValue(s);
    }

}
//  33.451363° -112.072678°
public class CoordinateArgument implements SerializableArgument<CoordinateValue> {
    private static final CoordinateArgument INSTANCE = new CoordinateArgument();
    public static final SerializableArgument.Type<CoordinateArgument> TYPE = SerializableArgument.singletonType(INSTANCE);

    @Override
    public CoordinateValue parse(StringReader reader, @NonNull ParseContext context) throws CommandSyntaxException {
        int argBeginning = reader.getCursor();
        if (!reader.canRead()) {
            reader.skip();
        }
        while (reader.canRead()) {
            reader.skip();
        }
        String value = reader.getString().substring(argBeginning, reader.getCursor());
        return CoordinateValue.fromString(value);
    }

    @Override
    public @NonNull Type<? extends SerializableArgument<CoordinateValue>> type() {
        return TYPE;
    }

    public static ArgumentType<CoordinateValue> coordinateArgumentType() {
        return INSTANCE.toBrigadier();
    }
}


