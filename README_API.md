# Hướng dẫn tích hợp & sử dụng REST API với Retrofit

Tài liệu này hướng dẫn cách sử dụng Retrofit client dùng chung được thiết lập tại `com.group3.lostnfoundapplication.network` phục vụ cho toàn bộ ứng dụng.

---

## 1. Cơ chế Hoạt động & Cấu trúc Client

### 1.1. Tự động Đính kèm JWT Token (Authentication Interceptor)
Tất cả các API request gọi thông qua `ApiClient` sẽ tự động đính kèm ID Token của Firebase Authentication vào header `Authorization: Bearer <JWT_TOKEN>`.
Cơ chế hoạt động được triển khai trong `AuthTokenInterceptor` tại `ApiClient.java`:
1. Interceptor hoạt động ở background thread (network thread của OkHttp).
2. Gọi `FirebaseAuth.getInstance().getCurrentUser()` để lấy thông tin phiên đăng nhập.
3. Sử dụng `Tasks.await(user.getIdToken(false))` để lấy ID Token mới nhất đồng bộ (sync) mà không làm nghẽn Main Thread.
4. Đính kèm token vào header `Authorization` của Request mới và tiếp tục gửi đi.

> [!NOTE]
> Nếu người dùng chưa đăng nhập, Interceptor sẽ bỏ qua bước thêm header và tiếp tục gửi request ẩn danh.

### 1.2. Cấu trúc Response Wrapper (`ApiResponse.java`)
Tất cả các endpoint trả về từ server đều được bao bọc (wrap) bởi lớp generic `ApiResponse<T>` để đồng bộ cấu trúc dữ liệu JSON:
```json
{
  "success": true,
  "message": "Thao tác thành công",
  "data": { ... } // Có thể là một Đối tượng (Object) hoặc Danh sách (Array)
}
```

---

## 2. Các Endpoint Hiện có (`ApiService.java`)

```java
public interface ApiService {
    // GET /posts?page=1&limit=10
    @GET("posts")
    Call<ApiResponse<List<Post>>> getPosts(@Query("page") Integer page, @Query("limit") Integer limit);

    // GET /posts?type=lost&category=electronics (Lọc động)
    @GET("posts")
    Call<ApiResponse<List<Post>>> getFilteredPosts(@QueryMap Map<String, String> filters);

    // GET /posts/:id
    @GET("posts/{id}")
    Call<ApiResponse<Post>> getPostById(@Path("id") String id);

    // POST /posts
    @POST("posts")
    Call<ApiResponse<Post>> createPost(@Body Post post);

    // PATCH /posts/:id
    @PATCH("posts/{id}")
    Call<ApiResponse<Post>> updatePost(@Path("id") String id, @Body Post post);

    // GET /me/posts?page=1&limit=10
    @GET("me/posts")
    Call<ApiResponse<List<Post>>> getMyPosts(@Query("page") Integer page, @Query("limit") Integer limit);
}
```

---

## 3. Ví dụ Code Mẫu

### 3.1. Gọi GET /posts (Lấy danh sách bài đăng)
Ví dụ dưới đây hướng dẫn cách khởi tạo cuộc gọi, cách nhận phản hồi bọc bởi `ApiResponse`, và kiểm tra dữ liệu:

```java
import android.util.Log;
import com.group3.lostnfoundapplication.models.Post;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.network.ApiResponse;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public void fetchPostsFeed(int page, int limit) {
    // 1. Khởi tạo call từ singleton service
    Call<ApiResponse<List<Post>>> call = ApiClient.getService().getPosts(page, limit);

    // 2. Thực hiện enqueue call bất đồng bộ
    call.enqueue(new Callback<ApiResponse<List<Post>>>() {
        @Override
        public void onResponse(Call<ApiResponse<List<Post>>> call, Response<ApiResponse<List<Post>>> response) {
            if (response.isSuccessful() && response.body() != null) {
                ApiResponse<List<Post>> apiResponse = response.body();
                
                // Kiểm tra trạng thái success từ Backend JSON
                if (apiResponse.isSuccess()) {
                    List<Post> postsList = apiResponse.getData();
                    Log.d("API_TEST", "Tải thành công " + postsList.size() + " bài đăng.");
                    
                    for (Post post : postsList) {
                        Log.d("API_TEST", "Bài đăng: " + post.getTitle() + " | Loại: " + post.getType());
                    }
                } else {
                    Log.e("API_TEST", "Lỗi nghiệp vụ: " + apiResponse.getMessage());
                }
            } else {
                Log.e("API_TEST", "Lỗi HTTP: " + response.code());
            }
        }

        @Override
        public void onFailure(Call<ApiResponse<List<Post>>> call, Throwable t) {
            Log.e("API_TEST", "Lỗi kết nối mạng: " + t.getMessage(), t);
        }
    });
}
```

### 3.2. Gọi POST /posts (Tạo bài đăng mới)
Ví dụ tạo bài đăng mới truyền kèm đối tượng JSON trong Body. Token của người đăng tự động được đính kèm ở header thông qua OkHttp interceptor:

```java
import android.util.Log;
import com.group3.lostnfoundapplication.models.Post;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.network.ApiResponse;
import java.util.ArrayList;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public void createNewLostItem() {
    // 1. Tạo đối tượng Post
    Post newPost = new Post();
    newPost.setTitle("Mất ví da tại cổng trường Đại học");
    newPost.setDescription("Ví màu xanh navy, bên trong có thẻ sinh viên và CCCD tên Trần Văn A");
    newPost.setCategory("wallets");
    newPost.setType("lost");
    newPost.setStatus("open");
    newPost.setLocation("Cổng trường Đại học");
    
    List<String> images = new ArrayList<>();
    images.add("https://link-anh-firebase-storage.com/photo.jpg");
    newPost.setImageUrls(images);

    // 2. Khởi tạo call từ singleton service
    Call<ApiResponse<Post>> call = ApiClient.getService().createPost(newPost);

    // 3. Thực hiện gửi yêu cầu
    call.enqueue(new Callback<ApiResponse<Post>>() {
        @Override
        public void onResponse(Call<ApiResponse<Post>> call, Response<ApiResponse<Post>> response) {
            if (response.isSuccessful() && response.body() != null) {
                ApiResponse<Post> apiResponse = response.body();
                
                if (apiResponse.isSuccess()) {
                    Post savedPost = apiResponse.getData();
                    Log.d("API_TEST", "Đã tạo thành công bài đăng! ID=" + savedPost.getId());
                } else {
                    Log.e("API_TEST", "Server từ chối tạo: " + apiResponse.getMessage());
                }
            } else {
                Log.e("API_TEST", "Yêu cầu thất bại, mã lỗi: " + response.code());
            }
        }

        @Override
        public void onFailure(Call<ApiResponse<Post>> call, Throwable t) {
            Log.e("API_TEST", "Không kết nối được server: " + t.getMessage(), t);
        }
    });
}
```
