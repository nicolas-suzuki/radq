package com.aden.radq;

import static com.aden.radq.utils.NotificationView.showSnackbar;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.aden.radq.model.Account;
import com.aden.radq.model.Contact;
import com.aden.radq.utils.Base64CustomConverter;
import com.aden.radq.utils.FirebaseConnector;
import com.aden.radq.utils.SettingsStorage;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.util.Objects;

public class AddContactActivity extends AppCompatActivity {
    //Views
    private EditText etContactEmail;
    private View thisRootView;

    SettingsStorage settingsStorage;

    @Override
    public final void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.add_contact_activity);
        thisRootView = findViewById(R.id.clAddContactActivity);

        //Initialize views
        Button btAddContact = findViewById(R.id.btSaveCreateAccount);
        etContactEmail = findViewById(R.id.etCreateAccountEmail);

        //Start settings class to get stored pref data
        settingsStorage = new SettingsStorage(AddContactActivity.this);

        btAddContact.setOnClickListener(v -> {
            if(etContactEmail.getText().toString().isEmpty()){
                showSnackbar(thisRootView, getString(R.string.error_no_email));
            } else {
                final String contactIdentifier = Base64CustomConverter.encodeBase64(etContactEmail.getText().toString());
                final String loggedUserID = settingsStorage.getIdentifierKey();
                if (loggedUserID == null || loggedUserID.isEmpty()) {
                    showSnackbar(thisRootView, getString(R.string.alert_not_logged_message));
                    return;
                }
                if (contactIdentifier.equals(loggedUserID)) {
                    showSnackbar(thisRootView, getString(R.string.snackbar_error_self_contact));
                    return;
                }

                DatabaseReference databaseReference = FirebaseConnector.getFirebase().
                        child("accounts").
                        child(contactIdentifier);

                databaseReference.addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (!loggedUserID.equals(settingsStorage.getIdentifierKey())) {
                            return;
                        }
                        if(snapshot.getValue() == null){
                            showSnackbar(thisRootView, getString(R.string.snackbar_error_contact_not_found));
                        } else {
                            //Get contact data
                            Account contactAccount = snapshot.getValue(Account.class);

                            Contact contact = new Contact();
                            contact.setId(contactIdentifier);
                            contact.setEmail(Objects.requireNonNull(contactAccount).getEmail());
                            contact.setName(contactAccount.getName());

                            DatabaseReference contactReference = FirebaseConnector.getFirebase().
                                    child("contacts").
                                    child(loggedUserID).
                                    child(contactIdentifier);

                            contactReference.setValue(contact).addOnCompleteListener(AddContactActivity.this, task -> {
                                if (!loggedUserID.equals(settingsStorage.getIdentifierKey())) {
                                    return;
                                }
                                if(task.isSuccessful()){
                                    showSnackbar(thisRootView, getString(R.string.snackbar_contact_added_successfully));
                                } else {
                                    showSnackbar(thisRootView, getString(R.string.snackbar_unknown_error_adding_contact));
                                }
                            });
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {

                    }
                });
            }
        });
    }
}