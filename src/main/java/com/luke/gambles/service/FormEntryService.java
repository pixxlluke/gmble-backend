package com.luke.gambles.service;

import com.luke.gambles.model.FormEntry;
import com.luke.gambles.model.User;
import com.luke.gambles.repository.FormEntryRepository;
import com.luke.gambles.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FormEntryService {

    private final FormEntryRepository formEntryRepo;
    private final UserRepository userRepo;
    private final OpenAISeekService deepSeekService;

    public FormEntryService(FormEntryRepository formEntryRepo,
                            UserRepository userRepo,
                            OpenAISeekService deepSeekService) {
        this.formEntryRepo = formEntryRepo;
        this.userRepo = userRepo;
        this.deepSeekService = deepSeekService;
    }

    public FormEntry saveForm(FormEntry entry) {
        return formEntryRepo.save(entry);
    }

    public List<FormEntry> findAll() {
        return formEntryRepo.findAll();
    }

    @Transactional
    public FormEntry setSecondUser(Long formEntryId, User secondUser) {

        FormEntry entry = formEntryRepo.findById(formEntryId)
                .orElseThrow(() -> new RuntimeException("FormEntry mit ID " + formEntryId + " nicht gefunden"));


        User userFromDb = userRepo.findById(secondUser.getId())
                .orElseThrow(() -> new RuntimeException("User mit ID " + secondUser.getId() + " nicht gefunden"));


        entry.setSecondUser(userFromDb);


        if (hasAllRequiredFields(entry)) {
            performDeepSeekAnalysis(entry);
        } else {
            System.out.println("Nicht alle erforderlichen Felder sind gefüllt");
            entry.setTest(3);
        }

        return formEntryRepo.save(entry);
    }

    private boolean hasAllRequiredFields(FormEntry entry) {
        return entry.getField1() != null && !entry.getField1().trim().isEmpty() &&
                entry.getField2() != null && !entry.getField2().trim().isEmpty() &&
                entry.getField3() != null && !entry.getField3().trim().isEmpty() &&
                entry.getField4() != null && !entry.getField4().trim().isEmpty();
    }

    private void performDeepSeekAnalysis(FormEntry entry) {
        try {
            System.out.println("Starte DeepSeek-Analyse für FormEntry ID: " + entry.getId());
            System.out.println("Field1 (API-Key): " + maskApiKey(entry.getField1()));
            System.out.println("Field2 (URL): " + entry.getField2());
            System.out.println("Field3 (DeepSeek Key): " + maskApiKey(entry.getField3()));
            System.out.println("Field4 (Anfrage): " + entry.getField4());


            String firstApiResponse = deepSeekService.callExternalApi(
                    entry.getField2(),
                    entry.getField1()
            );

            System.out.println("Erste API Response erhalten: " +
                    (firstApiResponse.length() > 100 ?
                            firstApiResponse.substring(0, 100) + "..." :
                            firstApiResponse));


            int analysisResult = deepSeekService.analyzeWithGemini(
                    firstApiResponse,
                    entry.getField4(),
                    entry.getField3()
            );


            entry.setTest(analysisResult);


            updateUserWins(entry, analysisResult);

            System.out.println("DeepSeek-Analyse abgeschlossen. Ergebnis: " + analysisResult + " (gespeichert in 'test'-Feld)");

        } catch (Exception e) {
            System.err.println("Fehler bei der DeepSeek-Analyse: " + e.getMessage());
            e.printStackTrace();
            entry.setTest(3);
        }
    }


    @Transactional
    public void updateUserWins(FormEntry entry, int analysisResult) {
        User user = entry.getUser();
        User secondUser = entry.getSecondUser();

        if (user == null || secondUser == null) {
            System.err.println("Benutzer oder SecondUser nicht gefunden. Kann Wins nicht aktualisieren.");
            return;
        }


        switch (analysisResult) {
            case 1:
                user.setWins(user.getWins() + 1);
                userRepo.save(user);
                System.out.println("Wins von User ID " + user.getId() + " erhöht auf: " + user.getWins());
                break;

            case 2:
                secondUser.setWins(secondUser.getWins() + 1);
                userRepo.save(secondUser);
                System.out.println("Wins von SecondUser ID " + secondUser.getId() + " erhöht auf: " + secondUser.getWins());
                break;

            case 3:
                System.out.println("Unentschieden (3) - Keine Wins erhöht");
                break;

            default:
                System.err.println("Ungültiges Analyseergebnis: " + analysisResult);
                break;
        }
    }

    private String maskApiKey(String apiKey) {
        if (apiKey == null || apiKey.length() <= 8) {
            return "***";
        }
        return apiKey.substring(0, 4) + "..." + apiKey.substring(apiKey.length() - 4);
    }
}