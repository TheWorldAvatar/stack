package com.cmclinnovations.stack.clients.docker;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.SystemUtils;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.io.TempDir;

import com.github.dockerjava.api.command.CreateContainerCmd;
import com.github.dockerjava.api.command.PullImageCmd;
import com.github.dockerjava.api.command.PullImageResultCallback;
import com.github.dockerjava.api.command.RemoveContainerCmd;
import com.github.dockerjava.api.command.StartContainerCmd;

public class DockerClientTest {

    @TempDir
    Path tempDir;

    private static final String TEST_MESSAGE = "testing123\n";

    private static DockerClient dockerAPI;
    private static String containerId;

    @BeforeAll
    public static void setup() {
        dockerAPI = DockerClient.getInstance();

        String image = "busybox:latest";

        com.github.dockerjava.api.DockerClient dockerClient = dockerAPI.getInternalClient();

        if (dockerClient.listImagesCmd().withImageNameFilter(image).exec().isEmpty()) {
            // No image with the requested image ID, so try to pull image
            try (PullImageCmd pullImageCmd = dockerClient.pullImageCmd(image)) {
                pullImageCmd
                        .exec(new PullImageResultCallback())
                        .awaitCompletion();
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Docker image pull command interupted", ex);
            }
        }

        try (CreateContainerCmd createContainerCmd = dockerClient.createContainerCmd(image)) {
            containerId = createContainerCmd.withName("testContainer")
                    .withCmd("tail", "-f", "/dev/null")
                    .exec().getId();
            try (StartContainerCmd startContainerCmd = dockerClient.startContainerCmd(containerId)) {
                startContainerCmd.exec();
            }
        }
    }

    @AfterAll
    public static void tearDown() {
        if (null != dockerAPI && null != containerId) {
            try (RemoveContainerCmd removeContainerCmd = dockerAPI.getInternalClient()
                    .removeContainerCmd(containerId)) {
                removeContainerCmd.withForce(true)
                        .withRemoveVolumes(true)
                        .exec();
            }
        }
    }

    @Test
    public void dirTest(TestInfo testInfo) {
        String remoteDir = "/" + testInfo.getTestMethod().orElseThrow().getName() + "/dir";

        Assertions.assertFalse(dockerAPI.directoryExists(containerId, remoteDir));
        dockerAPI.makeDir(containerId, remoteDir);
        Assertions.assertTrue(dockerAPI.directoryExists(containerId, remoteDir));
        dockerAPI.deleteDirectory(containerId, remoteDir);
        Assertions.assertFalse(dockerAPI.directoryExists(containerId, remoteDir));
    }

    @Test
    public void testSendFilesContent(TestInfo testInfo) {
        String remoteBaseDir = "/" + testInfo.getTestMethod().orElseThrow().getName() + "/";
        String filename = "file.txt";
        String filePath = remoteBaseDir + filename;

        Assertions.assertFalse(dockerAPI.fileExists(containerId, filePath));
        dockerAPI.sendFilesContent(containerId, Map.of(filename, TEST_MESSAGE.getBytes()), remoteBaseDir);
        Assertions.assertTrue(dockerAPI.fileExists(containerId, filePath));
        dockerAPI.deleteFile(containerId, filePath);
        Assertions.assertFalse(dockerAPI.fileExists(containerId, filePath));
    }

    @Test
    public void testSendFileContent(TestInfo testInfo) {
        String remoteBaseDir = "/" + testInfo.getTestMethod().orElseThrow().getName() + "/";
        String filename = "file.txt";
        String filePath = remoteBaseDir + filename;

        Assertions.assertFalse(dockerAPI.fileExists(containerId, filePath));
        dockerAPI.sendFileContent(containerId, Path.of(filePath), TEST_MESSAGE.getBytes());
        Assertions.assertTrue(dockerAPI.fileExists(containerId, filePath));
        dockerAPI.deleteFile(containerId, filePath);
        Assertions.assertFalse(dockerAPI.fileExists(containerId, filePath));
    }

    @Test
    public void testSendFiles(TestInfo testInfo) throws IOException {
        String remoteBaseDir = "/" + testInfo.getTestMethod().orElseThrow().getName() + "/";
        String dir1 = "testfolder/";
        String dir2 = "testfolder2/";

        File testDir2 = Files.createDirectories(tempDir.resolve(dir1).resolve(dir2)).toFile();
        File testFile2_1 = createFile(testDir2, "testFile2.1.txt", "Test text 2.1");
        createFile(testDir2, "testFile2.2.txt", "Test text 2.2");
        File testDir1 = testDir2.getParentFile();
        File testFile1 = createFile(testDir1, "testFile1.txt", "Test text 1");

        Assertions.assertFalse(dockerAPI.directoryExists(containerId, remoteBaseDir + dir1 + dir2));

        Path rootPath = tempDir;
        dockerAPI.sendFiles(containerId,
                rootPath.toString(), List.of(
                        rootPath.relativize(testFile1.toPath()).toString(),
                        rootPath.relativize(testFile2_1.toPath()).toString()),
                remoteBaseDir);

        Assertions.assertTrue(dockerAPI.fileExists(containerId, remoteBaseDir + dir1 + "testFile1.txt"));
        Assertions.assertTrue(dockerAPI.fileExists(containerId, remoteBaseDir + dir1 + dir2 + "testFile2.1.txt"));
        Assertions.assertFalse(dockerAPI.fileExists(containerId, remoteBaseDir + dir1 + dir2 + "testFile2.2.txt"));
        dockerAPI.deleteDirectory(containerId, remoteBaseDir);
        Assertions.assertFalse(dockerAPI.directoryExists(containerId, remoteBaseDir));
    }

    @Test
    public void testSendFolder(TestInfo testInfo) throws IOException {
        String remoteBaseDir = "/" + testInfo.getTestMethod().orElseThrow().getName() + "/";
        String dir1 = "testfolder/";
        String dir2 = "testfolder2/";

        File testDir2 = Files.createDirectories(tempDir.resolve(dir1).resolve(dir2)).toFile();
        createFile(testDir2, "testFile2.1.txt", "Test text 2.1");
        createFile(testDir2, "testFile2.2.txt", "Test text 2.2");
        File testDir1 = testDir2.getParentFile();
        createFile(testDir1, "testFile1.txt", "Test text 1");

        Assertions.assertFalse(dockerAPI.directoryExists(containerId, remoteBaseDir + dir1 + dir2));
        dockerAPI.sendFolder(containerId, tempDir.toString(), remoteBaseDir);
        Assertions.assertTrue(dockerAPI.fileExists(containerId, remoteBaseDir + dir1 + dir2 + "testFile2.1.txt"));
        Assertions.assertTrue(dockerAPI.fileExists(containerId, remoteBaseDir + dir1 + dir2 + "testFile2.2.txt"));
        Assertions.assertTrue(dockerAPI.fileExists(containerId, remoteBaseDir + dir1 + "testFile1.txt"));
        dockerAPI.deleteDirectory(containerId, remoteBaseDir);
        Assertions.assertFalse(dockerAPI.directoryExists(containerId, remoteBaseDir));
    }

    private File createFile(File dir, String filename, String data) throws IOException {
        File file = new File(dir, filename);
        FileUtils.writeStringToFile(file, data, StandardCharsets.UTF_8);
        return file;
    }

    @Test
    public void testExecuteCommandSimpleTrue() {
        Assertions.assertEquals(0, dockerAPI.getCommandErrorCode(dockerAPI.executeSimpleCommand(containerId, "true")));
    }

    @Test
    public void testExecuteCommandSimpleFalse() {
        Assertions.assertEquals(1, dockerAPI.getCommandErrorCode(dockerAPI.executeSimpleCommand(containerId, "false")));
    }

    @Test
    public void testExecuteLongCommand() {
        Assertions.assertEquals(0, dockerAPI
                .getCommandErrorCode(dockerAPI.createComplexCommand(containerId, "sh", "-c", "sleep 2 && true")
                        .withEvaluationTimeout(1).exec()));
    }

    @Test
    public void testExecuteCommandHereDoc() {

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        dockerAPI.createComplexCommand(containerId, "cat", "-")
                .withOutputStream(outputStream)
                .withErrorStream(outputStream)
                .withHereDocument(TEST_MESSAGE)
                .exec();

        Assertions.assertEquals(TEST_MESSAGE, outputStream.toString());
    }

    @Test
    public void testExecuteCommandIOFromString() {

        Assumptions.assumeFalse(SystemUtils.IS_OS_WINDOWS,
                "Passing a non-null value to ComplexCommand::withInputStream doesn't work when calling Docker via the Windows named pipe.");

        ByteArrayInputStream inputStream = new ByteArrayInputStream(TEST_MESSAGE.getBytes());

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        dockerAPI.createComplexCommand(containerId, "head", "-n", "1")
                .withInputStream(inputStream)
                .withOutputStream(outputStream)
                .withErrorStream(outputStream)
                .exec();

        Assertions.assertEquals(TEST_MESSAGE, outputStream.toString());
    }

    @Test
    public void testExecuteCommandIOFromFile() {

        Assumptions.assumeFalse(SystemUtils.IS_OS_WINDOWS,
                "Passing a non-null value to ComplexCommand::withInputStream doesn't work when calling Docker via the Windows named pipe.");

        InputStream inputStream = DockerClientTest.class.getResourceAsStream("testFile.txt");

        OutputStream outputStream = new ByteArrayOutputStream();

        dockerAPI.createComplexCommand(containerId, "head", "-n", "3")
                .withInputStream(inputStream)
                .withOutputStream(outputStream)
                .withErrorStream(outputStream)
                .exec();

        String result = outputStream.toString();
        String expected = "1.abcd\n2.efdh\n3.abcd\n";
        Assertions.assertEquals(expected, result);
    }

}
