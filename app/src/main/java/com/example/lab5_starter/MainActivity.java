package com.example.lab5_starter;

import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity implements CityDialogFragment.CityDialogListener {

    private ArrayList<City> cityArrayList;
    private ArrayAdapter<City> cityArrayAdapter;
    private FirebaseFirestore db;
    private CollectionReference citiesRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = FirebaseFirestore.getInstance();
        citiesRef = db.collection("cities");

        // Set views
        Button addCityButton = findViewById(R.id.buttonAddCity);
        ListView cityListView = findViewById(R.id.listviewCities);

        // create city array
        cityArrayList = new ArrayList<>();
        cityArrayAdapter = new CityArrayAdapter(this, cityArrayList);
        cityListView.setAdapter(cityArrayAdapter);

        // Snapshot listener for real-time updates from Firestore
        citiesRef.addSnapshotListener((QuerySnapshot value, FirebaseFirestoreException error) -> {
            if (error != null) {
                Log.e("Firestore", "Listen failed.", error);
                return;
            }

            if (value != null) {
                cityArrayList.clear();
                for (QueryDocumentSnapshot doc : value) {
                    String city = doc.getString("name");
                    String province = doc.getString("province");
                    cityArrayList.add(new City(city, province));
                }
                cityArrayAdapter.notifyDataSetChanged();
            }
        });

        // Set listeners
        addCityButton.setOnClickListener(view -> {
            CityDialogFragment cityDialogFragment = new CityDialogFragment();
            cityDialogFragment.show(getSupportFragmentManager(), "Add City");
        });

        cityListView.setOnItemClickListener((adapterView, view, i, l) -> {
            City city = cityArrayAdapter.getItem(i);
            CityDialogFragment cityDialogFragment = CityDialogFragment.newInstance(city);
            cityDialogFragment.show(getSupportFragmentManager(), "City Details");
        });

        // Long click to delete a city
        cityListView.setOnItemLongClickListener((parent, view, position, id) -> {
            City cityToDelete = cityArrayList.get(position);
            deleteCity(cityToDelete);
            return true;
        });
    }

    @Override
    public void updateCity(City city, String newName, String newProvince) {
        String oldName = city.getName();

        // If the name changed, we delete the old document and create a new one
        // since the name is used as the document ID.
        if (!oldName.equals(newName)) {
            citiesRef.document(oldName).delete();
        }

        // Update city object and save to Firestore
        city.setName(newName);
        city.setProvince(newProvince);
        citiesRef.document(newName).set(city);
    }

    @Override
    public void addCity(City city) {
        // Add new city to Firestore using name as document ID
        citiesRef.document(city.getName()).set(city)
                .addOnSuccessListener(aVoid -> Log.d("Firestore", "Document successfully written!"))
                .addOnFailureListener(e -> Log.w("Firestore", "Error writing document", e));
    }

    public void deleteCity(City city) {
        // Tell Firestore to delete the document matching the city's name
        citiesRef.document(city.getName())
                .delete()
                .addOnSuccessListener(aVoid -> Log.d("Firestore", "City successfully deleted!"))
                .addOnFailureListener(e -> Log.e("Firestore", "Error deleting city", e));
    }
}
