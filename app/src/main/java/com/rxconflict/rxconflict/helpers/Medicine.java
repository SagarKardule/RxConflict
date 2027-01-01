package com.rxconflict.rxconflict.helpers;

import android.content.Intent;
import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.IntentCompat;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Immutable medicine details. Persist the fields, not the temporary Android parcel. */
public final class Medicine implements Parcelable {
    private static final String EXTRA_MEDICINE = "com.rxconflict.rxconflict.extra.MEDICINE";

    private final String id;
    private final String name;
    private final List<Ingredient> ingredients;

    public Medicine(String name, List<Ingredient> ingredients) {
        this(UUID.randomUUID().toString(), name, ingredients);
    }

    /** Reuse the original ID when loading or editing a saved medicine. */
    public Medicine(String id, String name, List<Ingredient> ingredients) {
        this.id = requireText(id, "Medicine ID");
        this.name = requireText(name, "Medicine name");
        List<Ingredient> copy = new ArrayList<>(ingredients);
        for (Ingredient ingredient : copy) {
            Objects.requireNonNull(ingredient, "Ingredient");
        }
        this.ingredients = Collections.unmodifiableList(copy);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<Ingredient> getIngredients() {
        return ingredients;
    }

    public Intent putInto(Intent intent) {
        return intent.putExtra(EXTRA_MEDICINE, this);
    }

    @Nullable
    public static Medicine fromIntent(@NonNull Intent intent) {
        return IntentCompat.getParcelableExtra(intent, EXTRA_MEDICINE, Medicine.class);
    }

    private static String requireText(String value, String field) {
        String trimmed = Objects.requireNonNull(value, field).trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return trimmed;
    }

    @Override
    public void writeToParcel(@NonNull Parcel dest, int flags) {
        dest.writeString(id);
        dest.writeString(name);
        dest.writeTypedList(ingredients);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public static final Creator<Medicine> CREATOR = new Creator<Medicine>() {
        @Override
        public Medicine createFromParcel(Parcel source) {
            return new Medicine(source.readString(), source.readString(),
                    source.createTypedArrayList(Ingredient.CREATOR));
        }

        @Override
        public Medicine[] newArray(int size) {
            return new Medicine[size];
        }
    };

    /** One active ingredient and its strength as printed on the label, e.g. 2.5 mg/5 mL. */
    public static final class Ingredient implements Parcelable {
        private final String name;
        private final BigDecimal amount;
        private final String unit;

        public Ingredient(String name, BigDecimal amount, String unit) {
            this.name = requireText(name, "Ingredient name");
            this.amount = Objects.requireNonNull(amount, "Amount");
            if (amount.signum() <= 0) {
                throw new IllegalArgumentException("Amount must be positive");
            }
            this.unit = requireText(unit, "Unit");
        }

        public String getName() {
            return name;
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public String getUnit() {
            return unit;
        }

        @Override
        public void writeToParcel(@NonNull Parcel dest, int flags) {
            dest.writeString(name);
            dest.writeString(amount.toString());
            dest.writeString(unit);
        }

        @Override
        public int describeContents() {
            return 0;
        }

        public static final Creator<Ingredient> CREATOR = new Creator<Ingredient>() {
            @Override
            public Ingredient createFromParcel(Parcel source) {
                return new Ingredient(source.readString(), new BigDecimal(source.readString()),
                        source.readString());
            }

            @Override
            public Ingredient[] newArray(int size) {
                return new Ingredient[size];
            }
        };
    }
}
