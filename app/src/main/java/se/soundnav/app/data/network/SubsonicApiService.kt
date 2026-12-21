package se.soundnav.app.data.network

import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.QueryMap
import se.soundnav.app.data.network.model.SubsonicResponseWrapper

interface SubsonicApiService {

    @GET("ping.view")
    suspend fun ping(@QueryMap auth: Map<String, String>): SubsonicResponseWrapper

    @GET("search3.view")
    suspend fun search3(
        @QueryMap auth: Map<String, String>,
        @Query("query") query: String,
        @Query("songCount") songCount: Int = 20,
        @Query("songOffset") songOffset: Int = 0,
        @Query("albumCount") albumCount: Int = 0,
        @Query("albumOffset") albumOffset: Int = 0,
        @Query("artistCount") artistCount: Int = 0,
        @Query("artistOffset") artistOffset: Int = 0,
    ): SubsonicResponseWrapper

    @GET("getSong.view")
    suspend fun getSong(@QueryMap auth: Map<String, String>, @Query("id") id: String): SubsonicResponseWrapper

    @GET("getGenres.view")
    suspend fun getGenres(@QueryMap auth: Map<String, String>): SubsonicResponseWrapper

    @GET("getSimilarSongs2.view")
    suspend fun getSimilarSongs2(
        @QueryMap auth: Map<String, String>,
        @Query("id") id: String,
        @Query("count") count: Int = 50,
    ): SubsonicResponseWrapper

    @GET("getTopSongs.view")
    suspend fun getTopSongs(
        @QueryMap auth: Map<String, String>,
        @Query("artist") artist: String,
        @Query("count") count: Int = 50,
    ): SubsonicResponseWrapper

    @GET("setRating.view")
    suspend fun setRating(
        @QueryMap auth: Map<String, String>,
        @Query("id") id: String,
        @Query("rating") rating: Int,
    ): SubsonicResponseWrapper

    @GET("getSongsByGenre.view")
    suspend fun getSongsByGenre(
        @QueryMap auth: Map<String, String>,
        @Query("genre") genre: String,
        @Query("count") count: Int = 500,
        @Query("offset") offset: Int = 0,
    ): SubsonicResponseWrapper

    @GET("getArtists.view")
    suspend fun getArtists(@QueryMap auth: Map<String, String>): SubsonicResponseWrapper

    @GET("getPlaylists.view")
    suspend fun getPlaylists(@QueryMap auth: Map<String, String>): SubsonicResponseWrapper

    @GET("createPlaylist.view")
    suspend fun createPlaylist(
        @QueryMap auth: Map<String, String>,
        @Query("name") name: String,
    ): SubsonicResponseWrapper

    @GET("deletePlaylist.view")
    suspend fun deletePlaylist(
        @QueryMap auth: Map<String, String>,
        @Query("id") id: String,
    ): SubsonicResponseWrapper

    @GET("getStarred.view")
    suspend fun getStarred(@QueryMap auth: Map<String, String>): SubsonicResponseWrapper

    @GET("star.view")
    suspend fun star(
        @QueryMap auth: Map<String, String>,
        @Query("id") id: String,
    ): SubsonicResponseWrapper

    @GET("unstar.view")
    suspend fun unstar(
        @QueryMap auth: Map<String, String>,
        @Query("id") id: String,
    ): SubsonicResponseWrapper

    @GET("star.view")
    suspend fun starAlbum(
        @QueryMap auth: Map<String, String>,
        @Query("albumId") albumId: String,
    ): SubsonicResponseWrapper

    @GET("unstar.view")
    suspend fun unstarAlbum(
        @QueryMap auth: Map<String, String>,
        @Query("albumId") albumId: String,
    ): SubsonicResponseWrapper

    @GET("scrobble.view")
    suspend fun scrobble(
        @QueryMap auth: Map<String, String>,
        @Query("id") id: String,
        @Query("submission") submission: Boolean = true,
    ): SubsonicResponseWrapper

    @GET("getAlbumList2.view")
    suspend fun getAlbumList2(
        @QueryMap auth: Map<String, String>,
        @Query("type") type: String,
        @Query("size") size: Int = 20,
        @Query("offset") offset: Int = 0,
        @Query("genre") genre: String? = null,
    ): SubsonicResponseWrapper

    @GET("getAlbum.view")
    suspend fun getAlbum(
        @QueryMap auth: Map<String, String>,
        @Query("id") id: String,
    ): SubsonicResponseWrapper

    @GET("getArtist.view")
    suspend fun getArtist(
        @QueryMap auth: Map<String, String>,
        @Query("id") id: String,
    ): SubsonicResponseWrapper

    @GET("getArtistInfo.view")
    suspend fun getArtistInfo(
        @QueryMap auth: Map<String, String>,
        @Query("id") id: String,
    ): SubsonicResponseWrapper

    @GET("getLyrics.view")
    suspend fun getLyrics(
        @QueryMap auth: Map<String, String>,
        @Query("artist") artist: String,
        @Query("title") title: String,
    ): SubsonicResponseWrapper

    @GET("getLyricsBySongId.view")
    suspend fun getLyricsBySongId(
        @QueryMap auth: Map<String, String>,
        @Query("id") id: String,
    ): SubsonicResponseWrapper
}
