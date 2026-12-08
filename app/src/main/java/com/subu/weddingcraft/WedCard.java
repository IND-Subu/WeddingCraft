package com.subu.weddingcraft;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class WedCard {
    @SerializedName("folds")
    public List<Fold> folds;
    public static class Fold {
        @SerializedName("image")
        public String image;
    }
}