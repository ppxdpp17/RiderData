package com.example.appdrawer;

import java.util.List;
import okhttp3.MultipartBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;

public interface ApiService {
    @Multipart
    @POST("/upload") //O mesmo endpoint que foi definido no servidor Flask
    Call<ResponseBody> uploadFiles(@Part List<MultipartBody.Part> files);
}